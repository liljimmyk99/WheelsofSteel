package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.OrderMode
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderingTest {
    private var clock = 0L
    private val queue = QueueManager(now = { clock++ }, newId = { "e$clock" })
    private fun add(id: String) = queue.add(Song(SongSource.LOCAL, id, "T$id", "A", 1000), "t", "n")
    private fun ids() = queue.entries.map { it.song.sourceId }
    private fun entryId(songId: String) = queue.state.value.entries.first { it.song.sourceId == songId }.id

    private fun threeSongs() { add("a"); add("b"); add("c") }

    @Test fun firstComeIgnoresVotes() {
        threeSongs()
        queue.vote(entryId("c"), "g1", 1)
        assertEquals(listOf("a", "b", "c"), ids())
    }

    @Test fun byVotesSortsByScoreThenTimeAdded() {
        threeSongs()
        queue.setMode(OrderMode.BY_VOTES)
        queue.vote(entryId("c"), "g1", 1)
        queue.vote(entryId("c"), "g2", 1)
        queue.vote(entryId("b"), "g1", 1)
        assertEquals(listOf("c", "b", "a"), ids())
        queue.vote(entryId("a"), "g1", 1) // ties with b: a was added first
        assertEquals(listOf("c", "a", "b"), ids())
    }

    @Test fun downvotesSinkASong() {
        threeSongs()
        queue.setMode(OrderMode.BY_VOTES)
        queue.vote(entryId("a"), "g1", -1)
        assertEquals(listOf("b", "c", "a"), ids())
    }

    @Test fun oneVotePerGuestAndItCanChangeOrBeRemoved() {
        threeSongs()
        queue.setMode(OrderMode.BY_VOTES)
        val c = entryId("c")
        queue.vote(c, "g1", 1)
        queue.vote(c, "g1", 1)
        assertEquals(1, queue.state.value.score(c))
        queue.vote(c, "g1", -1)
        assertEquals(-1, queue.state.value.score(c))
        queue.vote(c, "g1", 0)
        assertEquals(0, queue.state.value.score(c))
        assertTrue(queue.state.value.votes.isEmpty())
        assertEquals(listOf("a", "b", "c"), ids())
    }

    @Test fun badVotesAreRejected() {
        threeSongs()
        assertFalse(queue.vote(entryId("a"), "g1", 2))
        assertFalse(queue.vote("nope", "g1", 1))
    }

    @Test fun switchingModeBackKeepsVotes() {
        threeSongs()
        queue.setMode(OrderMode.BY_VOTES)
        queue.vote(entryId("c"), "g1", 1)
        queue.setMode(OrderMode.FIRST_COME)
        assertEquals(listOf("a", "b", "c"), ids())
        queue.setMode(OrderMode.BY_VOTES)
        assertEquals(listOf("c", "a", "b"), ids())
    }

    @Test fun hostDragWorksInBothModesAndStaysPut() {
        threeSongs()
        assertTrue(queue.move(entryId("c"), 0))
        assertEquals(listOf("c", "a", "b"), ids())
        queue.setMode(OrderMode.BY_VOTES)
        queue.vote(entryId("b"), "g1", 1) // ties (c, a) fall back to time added, so a precedes c again
        assertEquals(listOf("b", "a", "c"), ids())
        queue.move(entryId("a"), 0) // dragging while sorted by votes freezes the shown order
        assertEquals(OrderMode.FIRST_COME, queue.state.value.mode)
        assertEquals(listOf("a", "b", "c"), ids())
        queue.vote(entryId("c"), "g1", 1) // later votes do not reshuffle it
        assertEquals(listOf("a", "b", "c"), ids())
        assertFalse(queue.move("nope", 0))
        queue.move(entryId("a"), 99)
        assertEquals(listOf("b", "c", "a"), ids())
    }

    @Test fun removingASongDropsItsVotes() {
        threeSongs()
        val a = entryId("a")
        queue.vote(a, "g1", 1)
        queue.remove(a)
        assertTrue(queue.state.value.votes.isEmpty())
    }
}
