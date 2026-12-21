package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.NextUp
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextUpTest {
    private fun entry(id: String, token: String) = QueueEntry(id, Song(SongSource.LOCAL, "s$id", "Title $id", "A", 1000), "n", 0, token)

    @Test fun firstEntryOwnerIsNext() {
        val entries = listOf(entry("1", "a"), entry("2", "b"))
        assertTrue(NextUp.isMine(entries, "a"))
        assertFalse(NextUp.isMine(entries, "b"))
    }

    @Test fun autoplayEntryNeverCounts() {
        assertFalse(NextUp.isMine(listOf(entry("autoplay-1", "a")), "a"))
    }

    @Test fun emptyQueueOrBlankTokenIsNeverNext() {
        assertFalse(NextUp.isMine(emptyList(), "a"))
        assertFalse(NextUp.isMine(listOf(entry("1", "")), ""))
    }
}
