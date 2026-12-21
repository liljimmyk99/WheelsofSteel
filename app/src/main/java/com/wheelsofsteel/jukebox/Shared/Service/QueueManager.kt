package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.AddResult
import com.wheelsofsteel.jukebox.Shared.Model.ExplicitFilter
import com.wheelsofsteel.jukebox.Shared.Model.FairPlay
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.OrderMode
import com.wheelsofsteel.jukebox.Shared.Model.Ordering
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.QueueState
import com.wheelsofsteel.jukebox.Shared.Model.Song
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

/**
 * The shared queue with its votes and order mode. The tablet is the single source of truth; the
 * server pushes every change to guests and the host screen observes [state]. Thread-safe because the
 * web server calls in from its own threads. Cleared when the session ends.
 */
class QueueManager(
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val settings: HostSettings = HostSettings(),
) {
    private val mutableState = MutableStateFlow(QueueState())

    /** Entries, votes and mode. Observe it like an `@Published` value. */
    val state: StateFlow<QueueState> = mutableState

    /** The queue in play order right now (applies the order mode). */
    val entries: List<QueueEntry> get() = Ordering.order(mutableState.value)

    /**
     * Adds [song] for the guest ([guestToken], [guestName]) after validating it; the client's song data is not trusted.
     * [byHost] is the host adding from the tablet: the lock and the fair-play limit are for guests, so they are skipped.
     */
    @Synchronized
    fun add(song: Song, guestToken: String, guestName: String, byHost: Boolean = false): AddResult {
        val current = mutableState.value
        if (current.locked && !byHost) return AddResult.Locked
        if (song.sourceId.isBlank() || song.title.isBlank() ||
            song.title.length > JukeboxConfig.MAX_TEXT_LENGTH || song.artist.length > JukeboxConfig.MAX_TEXT_LENGTH ||
            song.durationMs <= 0
        ) return AddResult.Invalid
        if (blocks(song)) return AddResult.Explicit
        if (current.entries.any { it.song.id == song.id }) return AddResult.Duplicate
        if (!byHost && FairPlay.atLimit(current.entries, guestToken, fairPlayLimit)) return AddResult.LimitReached
        if (current.entries.size >= JukeboxConfig.MAX_QUEUE_SIZE) return AddResult.QueueFull
        val entry = QueueEntry(newId(), song, guestName, now(), guestToken)
        mutableState.value = current.copy(entries = current.entries + entry)
        return AddResult.Added(entry)
    }

    /** The per-guest limit right now, 0 when fair play is off. Lowering it never removes songs already queued. */
    val fairPlayLimit: Int get() = if (settings.fairPlayEnabled.value) settings.maxSongsPerGuest.value else 0

    /** Emits the limit whenever the host changes it, so guests' counts can be re-pushed. */
    fun fairPlayLimitChanges(): Flow<Int> = combine(settings.fairPlayEnabled, settings.maxSongsPerGuest) { _, _ -> fairPlayLimit }

    /** True if [song] must not be offered or queued right now: the explicit filter is on and it looks explicit. */
    fun blocks(song: Song): Boolean = settings.explicitFilterEnabled.value && ExplicitFilter.isExplicit(song)

    /** The host just turned the filter on: takes explicit songs that are already waiting out of the queue. */
    @Synchronized
    fun removeBlocked() {
        mutableState.value.entries.filter { blocks(it.song) }.forEach { remove(it.id) }
    }

    /** Removes an entry and its votes. Returns false if it was not there. */
    @Synchronized
    fun remove(entryId: String): Boolean {
        val current = mutableState.value
        if (current.entries.none { it.id == entryId }) return false
        mutableState.value = current.copy(entries = current.entries.filterNot { it.id == entryId }, votes = current.votes - entryId)
        return true
    }

    /**
     * Removes everything a kicked guest left behind: all their entries (with those entries' votes) and the
     * votes they cast on other people's songs, so a removed guest no longer moves the order. Returns how many entries went.
     */
    @Synchronized
    fun removeByToken(token: String): Int {
        val current = mutableState.value
        val gone = current.entries.filter { it.addedByToken == token }.map { it.id }.toSet()
        mutableState.value = current.copy(
            entries = current.entries.filterNot { it.id in gone },
            votes = (current.votes - gone).mapValues { (_, byGuest) -> byGuest - token }.filterValues { it.isNotEmpty() },
        )
        return gone.size
    }

    /**
     * Records a guest's vote on an entry: [vote] is 1, -1, or 0 to take the vote back. One vote per
     * guest per song, so a new vote replaces the old one. False if the entry is unknown or [vote] is not -1, 0 or 1.
     */
    @Synchronized
    fun vote(entryId: String, token: String, vote: Int): Boolean {
        val current = mutableState.value
        if (vote !in -1..1 || current.entries.none { it.id == entryId }) return false
        val forEntry = current.votes[entryId].orEmpty().let { if (vote == 0) it - token else it + (token to vote) }
        mutableState.value = current.copy(votes = if (forEntry.isEmpty()) current.votes - entryId else current.votes + (entryId to forEntry))
        return true
    }

    /** Host picks first-come or by-votes ordering. Entries and votes are kept, so switching back and forth loses nothing. */
    @Synchronized
    fun setMode(mode: OrderMode) {
        mutableState.value = mutableState.value.copy(mode = mode)
    }

    /**
     * Host drag: puts [entryId] at [toIndex] of the order shown now. The shown order becomes the base
     * order and the mode returns to FIRST_COME, because a dragged order must not be re-sorted by votes
     * on the next vote. False if the entry is unknown.
     */
    @Synchronized
    fun move(entryId: String, toIndex: Int): Boolean {
        val shown = Ordering.order(mutableState.value).toMutableList()
        val entry = shown.firstOrNull { it.id == entryId } ?: return false
        shown.remove(entry)
        shown.add(toIndex.coerceIn(0, shown.size), entry)
        mutableState.value = mutableState.value.copy(entries = shown, mode = OrderMode.FIRST_COME)
        return true
    }

    /** Host puts [entryId] first in line (next to play). Same rules as [move] to index 0. False if the entry is unknown. */
    fun pinToNext(entryId: String): Boolean = move(entryId, 0)

    /** Host locks or unlocks the queue; while locked, [add] refuses with [AddResult.Locked]. Removing, voting and reordering still work. */
    @Synchronized
    fun setLocked(locked: Boolean) {
        mutableState.value = mutableState.value.copy(locked = locked)
    }

    /** The entry that plays next (head of the shown order), or null if the queue is empty. */
    fun peekNext(): QueueEntry? = entries.firstOrNull()

    /** Takes the next entry out of the queue to play it; its votes go with it. Null if the queue is empty. */
    @Synchronized
    fun popNext(): QueueEntry? = peekNext()?.also { remove(it.id) }

    /** Empties the queue and votes (the session ended). The mode and the lock go back to their defaults. */
    @Synchronized
    fun clear() {
        mutableState.value = QueueState()
    }
}
