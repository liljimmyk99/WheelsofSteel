package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.NowPlaying
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.SkipVote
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

    /** Starts the next queued song (this is also "skip" and "the song ended"). Returns it, or null if the queue is empty and playback goes idle. */
    @Synchronized
    fun advance(): QueueEntry? {
        val next = queue.popNext()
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
     * Queue empty and nothing playing: asks [source] for a song and plays it, if the host has autoplay on.
     * Checks again after the (suspending) lookup, because a guest may have queued a song meanwhile.
     */
    suspend fun autoplayIfIdle(source: AutoplaySource) {
        if (!canAutoplay()) return
        val song = source.next() ?: return
        synchronized(this) {
            if (!canAutoplay()) return
            val entry = QueueEntry(QueueEntry.AUTOPLAY_ID_PREFIX + now(), song, QueueEntry.AUTOPLAY_NAME, now())
            replace(NowPlaying(entry = entry, isPlaying = true, updatedAt = now()))
        }
    }

    private fun canAutoplay() = settings.autoplayEnabled.value && mutableState.value.entry == null && queue.peekNext() == null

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
        advance()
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
        replace(NowPlaying())
    }
}

/** What [PlaybackManager.castSkipVote] did: nothing ([DISABLED] by the host, [IDLE] nothing playing), counted the vote, or [SKIPPED] the song. */
enum class SkipVoteResult { DISABLED, IDLE, RECORDED, SKIPPED }
