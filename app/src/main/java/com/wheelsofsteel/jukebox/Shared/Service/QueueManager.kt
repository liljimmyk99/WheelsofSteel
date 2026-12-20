package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.AddResult
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.Song
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The shared queue. The tablet is the single source of truth; the server pushes every change to
 * guests. Thread-safe because the web server calls in from its own threads. Cleared when the session ends.
 */
class QueueManager(
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private val state = MutableStateFlow<List<QueueEntry>>(emptyList())

    /** The queue in play order. Observe it like an `@Published` value. */
    val entries: StateFlow<List<QueueEntry>> = state

    /** Adds [song] for the guest ([guestToken], [guestName]) after validating it; the client's song data is not trusted. */
    @Synchronized
    fun add(song: Song, guestToken: String, guestName: String): AddResult {
        if (song.sourceId.isBlank() || song.title.isBlank() ||
            song.title.length > JukeboxConfig.MAX_TEXT_LENGTH || song.artist.length > JukeboxConfig.MAX_TEXT_LENGTH ||
            song.durationMs < 0
        ) return AddResult.Invalid
        if (state.value.any { it.song.id == song.id }) return AddResult.Duplicate
        if (state.value.size >= JukeboxConfig.MAX_QUEUE_SIZE) return AddResult.QueueFull
        val entry = QueueEntry(newId(), song, guestName, now(), guestToken)
        state.value = state.value + entry
        return AddResult.Added(entry)
    }

    /** Removes an entry (host or, later, controls). Returns false if it was not there. */
    @Synchronized
    fun remove(entryId: String): Boolean {
        val before = state.value
        state.value = before.filterNot { it.id == entryId }
        return state.value.size != before.size
    }

    /** Empties the queue (the session ended). */
    @Synchronized
    fun clear() {
        state.value = emptyList()
    }
}
