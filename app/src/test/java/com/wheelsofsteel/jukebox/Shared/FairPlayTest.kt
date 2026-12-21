package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.FairPlay
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.QueueItem
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FairPlayTest {
    private fun entry(id: String, token: String) = QueueEntry(id, Song(SongSource.LOCAL, id, id, "A", 1000), "n", 0, token)
    private val entries = listOf(entry("1", "a"), entry("2", "b"), entry("3", "a"), entry("autoplay-4", ""))

    @Test fun countsOnlyThatGuestsSongs() {
        assertEquals(2, FairPlay.count(entries, "a"))
        assertEquals(1, FairPlay.count(entries, "b"))
        assertEquals(0, FairPlay.count(entries, ""))
    }

    @Test fun atLimitNeedsALimitAndAFullQuota() {
        assertTrue(FairPlay.atLimit(entries, "a", 2))
        assertFalse(FairPlay.atLimit(entries, "a", 3))
        assertFalse(FairPlay.atLimit(entries, "a", 0))
        assertFalse(FairPlay.atLimit(entries, "", 1))
    }

    @Test fun slotFreesWhenTheGuestsFirstSongStarts() {
        val items = entries.mapIndexed { i, e -> QueueItem(e, i * 1000L) }
        assertEquals(0L, FairPlay.slotFreesInMs(items, "a"))
        assertEquals(1000L, FairPlay.slotFreesInMs(items, "b"))
        assertNull(FairPlay.slotFreesInMs(items, "nobody"))
        assertEquals(2, FairPlay.quota(items, "a", 3).count)
    }
}
