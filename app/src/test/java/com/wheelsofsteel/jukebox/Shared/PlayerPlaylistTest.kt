package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.PlayerPlaylist
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerPlaylistTest {
    /** Stands in for ExoPlayer's list; removing the playing item is the bug, so it fails the test. */
    private class FakePlaylist(vararg ids: String, override var currentIndex: Int = 0) : PlayerPlaylist.Playlist {
        override val ids = ids.toMutableList()
        override fun remove(from: Int, to: Int) {
            check(currentIndex !in from until to) { "removed the playing song ${ids[currentIndex]}" }
            if (to <= currentIndex) currentIndex -= to - from
            ids.subList(from, to).clear()
        }
        override fun add(id: String) { ids += id }
    }

    @Test fun afterAGaplessChangeTheFinishedSongGoesAndThePlayingOneStays() {
        // A finished, H now plays at index 1; only a YouTube song (not loaded here) follows.
        val list = FakePlaylist("A", "H", currentIndex = 1)
        PlayerPlaylist.keepOnlyNext(list, nextId = null)
        assertEquals(listOf("H"), list.ids)
        assertEquals(0, list.currentIndex)
    }

    @Test fun afterAGaplessChangeTheNextLocalSongIsLoaded() {
        val list = FakePlaylist("A", "H", currentIndex = 1)
        PlayerPlaylist.keepOnlyNext(list, nextId = "N")
        assertEquals(listOf("H", "N"), list.ids)
    }

    @Test fun replacesAStaleNextSongAndLeavesARightOneAlone() {
        val stale = FakePlaylist("H", "X")
        PlayerPlaylist.keepOnlyNext(stale, nextId = "N")
        assertEquals(listOf("H", "N"), stale.ids)
        val right = FakePlaylist("H", "N")
        PlayerPlaylist.keepOnlyNext(right, nextId = "N")
        assertEquals(listOf("H", "N"), right.ids)
        val none = FakePlaylist("H")
        PlayerPlaylist.keepOnlyNext(none, nextId = null)
        assertEquals(listOf("H"), none.ids)
    }
}
