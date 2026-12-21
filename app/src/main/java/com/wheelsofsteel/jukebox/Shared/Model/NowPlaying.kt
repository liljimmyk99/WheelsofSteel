package com.wheelsofsteel.jukebox.Shared.Model

/**
 * What is playing right now. [entry] is null when nothing plays. Progress is stored as a point in time
 * ([positionMs] was true at [updatedAt]) so screens and guests can compute the live position themselves
 * instead of receiving an update every second. [notice] is a message for the host, e.g. why a song was skipped.
 */
data class NowPlaying(
    val entry: QueueEntry? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val updatedAt: Long = 0,
    val notice: String? = null,
) {
    /** Playback position at [now], counting the time since the last report while playing. */
    fun positionAt(now: Long): Long {
        val song = entry?.song ?: return 0
        val elapsed = if (isPlaying) now - updatedAt else 0
        return (positionMs + elapsed).coerceIn(0, song.durationMs)
    }

    /** Milliseconds left in the current song at [now]; 0 when nothing plays. */
    fun remainingAt(now: Long): Long = entry?.let { it.song.durationMs - positionAt(now) } ?: 0
}
