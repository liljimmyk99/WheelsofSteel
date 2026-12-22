package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.NowPlaying
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.SkipVote
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Single source of truth for what is playing. The players (Media3 for local songs, the YouTube view)
 * report into it and the screens and the web server observe [state]; the manager itself plays nothing,
 * so its rules can be unit-tested. It takes songs from the [queue] one at a time.
 */
class PlaybackManager(
    private val queue: QueueManager,
    val settings: HostSettings = HostSettings(),
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val mutableState = MutableStateFlow(NowPlaying())

    /** The current song and its progress. Observe it like an `@Published` value. */
    val state: StateFlow<NowPlaying> = mutableState

    private val mutableSkipVoters = MutableStateFlow<Set<String>>(emptySet())

    /** Tokens of the guests who voted to skip the current song; emptied on every song change. */
    val skipVoters: StateFlow<Set<String>> = mutableSkipVoters

    /** The song autoplay picked ahead of time, so an empty queue moves straight on to it instead of going idle in between. */
    private var nextAutoplay: Song? = null

    /** Songs in a row that could not play; at [JukeboxConfig.AUTOPLAY_MAX_FAILURES] autoplay stops picking more. */
    private var failuresInARow = 0

    /** Publishes [next] as the current state; a new song starts with no skip votes. */
    private fun replace(next: NowPlaying) {
        mutableSkipVoters.value = emptySet()
        mutableState.value = next
    }

    /**
     * A guest votes to skip ([vote] true) or takes the vote back, judged against the current [guestTokens].
     * Skips the song once enough guests voted. Returns what happened so the server can answer.
     */
    @Synchronized
    fun castSkipVote(token: String, vote: Boolean, guestTokens: Set<String>): SkipVoteResult {
        if (!settings.skipVoteEnabled.value) return SkipVoteResult.DISABLED
        if (mutableState.value.entry == null) return SkipVoteResult.IDLE
        mutableSkipVoters.value = if (vote) mutableSkipVoters.value + token else mutableSkipVoters.value - token
        if (!SkipVote.reached(mutableSkipVoters.value, guestTokens, settings.skipVotePercent.value)) return SkipVoteResult.RECORDED
        advance()
        return SkipVoteResult.SKIPPED
    }

    /**
     * Starts the next queued song, or autoplay's pick if the queue is empty (this is also "skip" and "the song ended").
     * Returns it, or null if there is neither and playback goes idle.
     */
    @Synchronized
    fun advance(): QueueEntry? {
        failuresInARow = 0
        return startNext()
    }

    /** [advance] without forgetting earlier failures, so [fail] can count them. */
    private fun startNext(): QueueEntry? {
        val next = queue.popNext() ?: takeAutoplay()
        replace(NowPlaying(entry = next, isPlaying = next != null, updatedAt = now()))
        return next
    }

    /** Host skip: stops the current song and starts the next one (or goes idle). Instant, no waiting on the player. */
    fun skip(): QueueEntry? = advance()

    /** Starts playing when nothing is playing and a song is waiting; called whenever the queue changes. */
    @Synchronized
    fun startIfIdle() {
        if (mutableState.value.entry == null && queue.peekNext() != null) advance()
    }

    /**
     * Has [source] pick the next autoplay song if none is waiting, and plays it if the queue is empty and nothing plays.
     * Called on every change, so the pick is normally ready before the current song ends. Does nothing while autoplay is off.
     * Whether to play is decided after the (suspending) lookup, because a guest may have queued a song meanwhile.
     */
    suspend fun autoplayIfIdle(source: AutoplaySource) {
        if (!canAutoplay()) return
        if (nextAutoplay == null) nextAutoplay = source.next() ?: return
        synchronized(this) {
            if (canAutoplay() && mutableState.value.entry == null && queue.peekNext() == null) startNext()
        }
    }

    /** Autoplay is on and has not just failed several times in a row. */
    private fun canAutoplay() = settings.autoplayEnabled.value && failuresInARow < JukeboxConfig.AUTOPLAY_MAX_FAILURES

    /** Hands over the waiting autoplay pick as an entry, or null; checks the explicit filter again, it may have been turned on since. */
    private fun takeAutoplay(): QueueEntry? {
        if (!canAutoplay()) return null
        val song = nextAutoplay.also { nextAutoplay = null }?.takeUnless { queue.blocks(it) } ?: return null
        return QueueEntry(QueueEntry.AUTOPLAY_ID_PREFIX + now(), song, QueueEntry.AUTOPLAY_NAME, now())
    }

    /** The song that will play after the current one, so a player can load it ahead of time. */
    fun peekNext(): QueueEntry? = queue.peekNext()

    /** Pauses or resumes the current song; a no-op while idle or when it already is in that state. */
    @Synchronized
    fun setPlaying(playing: Boolean) {
        val current = mutableState.value
        if (current.entry == null || current.isPlaying == playing) return
        mutableState.value = current.copy(isPlaying = playing, positionMs = current.positionAt(now()), updatedAt = now())
    }

    /** A player reports where it is (after a seek or when it resumes) so the stored position stays honest. */
    @Synchronized
    fun reportProgress(positionMs: Long) {
        val current = mutableState.value
        if (current.entry == null) return
        mutableState.value = current.copy(positionMs = positionMs, updatedAt = now())
    }

    /**
     * The song [entryId] cannot play (file missing, YouTube offline): skip it and keep [notice] for the host to read.
     * Ignored if that song is no longer the current one, so a late or repeated failure report cannot skip the next song.
     */
    @Synchronized
    fun fail(entryId: String, notice: String) {
        if (mutableState.value.entry?.id != entryId) return
        failuresInARow++
        startNext()
        mutableState.value = mutableState.value.copy(notice = notice)
    }

    /**
     * The YouTube player of [entryId] says it is playing or paused at [positionMs]; keeps the state in step.
     * Ignored if [entryId] is no longer the current song: reports arrive late, and a closing player must not
     * pause the song after it (issue #76).
     */
    @Synchronized
    fun youTubeState(entryId: String, playing: Boolean, positionMs: Long) {
        if (mutableState.value.entry?.id != entryId) return
        reportProgress(positionMs)
        setPlaying(playing)
    }

    /**
     * A player says the song [entryId] finished: play the next song. Ignored unless [entryId] is the current song,
     * so a late report, or the local player going empty when a YouTube song starts, cannot skip a second time (issue #76).
     */
    @Synchronized
    fun songEnded(entryId: String?) {
        if (entryId == null || mutableState.value.entry?.id != entryId) return
        advance()
    }

    /** Hides the host's notice once it has been read. */
    @Synchronized
    fun clearNotice() {
        mutableState.value = mutableState.value.copy(notice = null)
    }

    /** The host left the app: YouTube must not keep playing in the background, so pause it. Local songs are untouched. */
    @Synchronized
    fun pauseIfYouTube() {
        if (mutableState.value.entry?.song?.source == SongSource.YOUTUBE) setPlaying(false)
    }

    /** Goes idle (the session ended). */
    @Synchronized
    fun stop() {
        nextAutoplay = null
        failuresInARow = 0
        replace(NowPlaying())
    }
}

/** What [PlaybackManager.castSkipVote] did: nothing ([DISABLED] by the host, [IDLE] nothing playing), counted the vote, or [SKIPPED] the song. */
enum class SkipVoteResult { DISABLED, IDLE, RECORDED, SKIPPED }
