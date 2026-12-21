package com.wheelsofsteel.jukebox.Shared.Model

/**
 * Keeps the tablet player's list as "the playing song, then at most the next local song", so songs change
 * without a gap. Pure, so it is unit-tested without ExoPlayer; `PlaybackService` adapts the player to [Playlist].
 */
object PlayerPlaylist {
    /** The player calls this needs: the media ids in order, which one plays, and removing or adding items. */
    interface Playlist {
        val ids: List<String>
        val currentIndex: Int
        /** Removes items [from] (inclusive) to [to] (exclusive). */
        fun remove(from: Int, to: Int)
        /** Appends the queue entry [id]. */
        fun add(id: String)
    }

    /**
     * Leaves exactly one item after the playing one: [nextId] (the next local song), or none when it is null.
     * After a gapless change the finished song is still in front of the playing one; it goes first, so index 1
     * really is "the next song" and the playing song is never removed (issue #74).
     */
    fun keepOnlyNext(playlist: Playlist, nextId: String?) {
        if (playlist.currentIndex > 0) playlist.remove(0, playlist.currentIndex)
        val queued = if (playlist.ids.size > 1) playlist.ids[1] else null
        if (queued != nextId) {
            if (playlist.ids.size > 1) playlist.remove(1, playlist.ids.size)
            if (nextId != null) playlist.add(nextId)
        }
    }
}
