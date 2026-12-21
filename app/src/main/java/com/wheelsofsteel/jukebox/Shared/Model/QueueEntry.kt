package com.wheelsofsteel.jukebox.Shared.Model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * One song waiting in the queue. [addedBy] is the guest's display name; [addedByToken] stays on the
 * tablet (it is `@Transient`, never sent to guests, because the token is that guest's secret).
 */
@Serializable
data class QueueEntry(
    val id: String,
    val song: Song,
    val addedBy: String,
    val addedAt: Long,
    @Transient val addedByToken: String = "",
) {
    /** True for songs the jukebox picked itself because the queue was empty. */
    val isAutoplay: Boolean get() = id.startsWith(AUTOPLAY_ID_PREFIX)

    companion object {
        const val AUTOPLAY_ID_PREFIX = "autoplay-"
        /** Display name shown as "added by" on an autoplayed song. */
        const val AUTOPLAY_NAME = "Autoplay"
    }
}

/**
 * What a guest sees per queue row: the entry, when it is expected to start ([startsInMs] from now),
 * its net [score], and this guest's own vote ([myVote] is -1, 0 or 1).
 */
@Serializable data class QueueItem(val entry: QueueEntry, val startsInMs: Long, val score: Int = 0, val myVote: Int = 0)

/** Outcome of adding a song. */
sealed interface AddResult {
    data class Added(val entry: QueueEntry) : AddResult
    /** The song is not valid (blank title, absurd length). */
    data object Invalid : AddResult
    /** The same song is already in the queue. */
    data object Duplicate : AddResult
    data object QueueFull : AddResult
    /** The host locked the queue, so guests cannot add songs. */
    data object Locked : AddResult
    /** The guest already has as many songs queued as the host's fair-play limit allows. */
    data object LimitReached : AddResult
    /** The explicit filter is on and the song looks explicit. */
    data object Explicit : AddResult
}
