package com.wheelsofsteel.jukebox.NowPlaying.Model

import com.wheelsofsteel.jukebox.Shared.Model.NowPlaying
import com.wheelsofsteel.jukebox.Shared.Model.Ordering
import com.wheelsofsteel.jukebox.Shared.Model.QueueState
import com.wheelsofsteel.jukebox.Shared.Model.SongSource

/** One of the next songs shown under the player. */
data class UpNextItem(val id: String, val title: String, val artist: String)

/**
 * What the now playing section shows. [title] is null while nothing plays. [progress] is 0..1 and
 * [notice] is a message for the host (e.g. a song was skipped).
 */
data class NowPlayingState(
    val entryId: String = "",
    val title: String? = null,
    val artist: String = "",
    val source: SongSource? = null,
    val sourceId: String = "",
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isPlaying: Boolean = false,
    val upNext: List<UpNextItem> = emptyList(),
    val notice: String? = null,
) {
    /** How far into the song we are, 0..1. */
    val progress: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    companion object {
        /** How many upcoming songs are listed (spec: next 3 songs). */
        const val UP_NEXT_COUNT = 3

        /** Builds the screen state from what is playing and the queue, with the position worked out for [now]. */
        fun from(playing: NowPlaying, queue: QueueState, now: Long): NowPlayingState {
            val upNext = Ordering.order(queue).take(UP_NEXT_COUNT).map { UpNextItem(it.id, it.song.title, it.song.artist) }
            val song = playing.entry?.song ?: return NowPlayingState(upNext = upNext, notice = playing.notice)
            return NowPlayingState(
                entryId = playing.entry.id, title = song.title, artist = song.artist, source = song.source, sourceId = song.sourceId,
                positionMs = playing.positionAt(now), durationMs = song.durationMs, isPlaying = playing.isPlaying,
                upNext = upNext, notice = playing.notice,
            )
        }

        /** `m:ss` for a time in milliseconds (`h:mm:ss` from an hour up). */
        fun clock(ms: Long): String {
            val total = ms.coerceAtLeast(0) / 1000
            val (h, m, s) = Triple(total / 3600, total / 60 % 60, total % 60)
            return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
        }
    }
}
