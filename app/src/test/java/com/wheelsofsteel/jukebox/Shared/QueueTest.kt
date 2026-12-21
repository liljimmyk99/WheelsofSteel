package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.AddResult
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.PlayTimeEstimate
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueTest {
    private var clock = 0L
    private var ids = 0
    private val queue = QueueManager(now = { clock++ }, newId = { "e${ids++}" })
    private fun song(id: String, ms: Long = 1000, title: String = "T$id") = Song(SongSource.LOCAL, id, title, "A", ms)

    @Test fun addsInOrderAndStampsWhoAndWhen() {
        queue.add(song("1"), "tok1", "Dev")
        queue.add(song("2"), "tok2", "Sam")
        val entries = queue.entries
        assertEquals(listOf("Dev", "Sam"), entries.map { it.addedBy })
        assertEquals(listOf(0L, 1L), entries.map { it.addedAt })
    }

    @Test fun rejectsInvalidDuplicateAndOverflow() {
        assertEquals(AddResult.Invalid, queue.add(song("1", title = " "), "t", "n"))
        assertEquals(AddResult.Invalid, queue.add(song("1", ms = -1), "t", "n"))
        assertEquals(AddResult.Invalid, queue.add(song("1", ms = 0), "t", "n"))
        assertEquals(AddResult.Invalid, queue.add(song("1", title = "x".repeat(JukeboxConfig.MAX_TEXT_LENGTH + 1)), "t", "n"))
        queue.add(song("1"), "t", "n")
        assertEquals(AddResult.Duplicate, queue.add(song("1"), "t", "n"))
        repeat(JukeboxConfig.MAX_QUEUE_SIZE) { queue.add(song("x$it"), "t", "n") }
        assertEquals(AddResult.QueueFull, queue.add(song("last"), "t", "n"))
    }

    @Test fun removeAndClear() {
        queue.add(song("1"), "t", "n")
        val id = queue.entries.single().id
        assertTrue(queue.remove(id))
        assertTrue(!queue.remove(id))
        queue.add(song("2"), "t", "n")
        queue.clear()
        assertTrue(queue.entries.isEmpty())
    }

    @Test fun estimateIsSumOfDurationsAhead() {
        queue.add(song("1", 60_000), "t", "n")
        queue.add(song("2", 90_000), "t", "n")
        queue.add(song("3", 30_000), "t", "n")
        assertEquals(listOf(0L, 60_000L, 150_000L), PlayTimeEstimate.startsInMs(queue.entries))
        assertTrue(PlayTimeEstimate.startsInMs(emptyList()).isEmpty())
    }

    @Test fun pinToNextMovesToFrontAndReturnsToFirstComeOrder() {
        queue.add(song("1"), "t", "n"); queue.add(song("2"), "t", "n"); queue.add(song("3"), "t", "n")
        queue.setMode(com.wheelsofsteel.jukebox.Shared.Model.OrderMode.BY_VOTES)
        val third = queue.entries[2].id
        assertTrue(queue.pinToNext(third))
        assertEquals(third, queue.peekNext()?.id)
        assertEquals(com.wheelsofsteel.jukebox.Shared.Model.OrderMode.FIRST_COME, queue.state.value.mode)
        assertTrue(!queue.pinToNext("missing"))
    }

    @Test fun lockedQueueRefusesAddsButStillAllowsRemoveAndVote() {
        queue.add(song("1"), "t", "n")
        val id = queue.entries.single().id
        queue.setLocked(true)
        assertEquals(AddResult.Locked, queue.add(song("2"), "t", "n"))
        assertTrue(queue.vote(id, "g", 1))
        queue.setLocked(false)
        assertTrue(queue.add(song("2"), "t", "n") is AddResult.Added)
        queue.setLocked(true)
        queue.clear()
        assertTrue(!queue.state.value.locked)
    }

    @Test fun fairPlayLimitRefusesOnlyWhenOnAndFull() {
        val settings = com.wheelsofsteel.jukebox.Shared.Service.HostSettings()
        val limited = QueueManager(settings = settings)
        limited.add(song("1"), "a", "A"); limited.add(song("2"), "a", "A"); limited.add(song("3"), "a", "A")
        assertTrue(limited.add(song("4"), "a", "A") is AddResult.Added) // off by default
        settings.setFairPlayEnabled(true) // default limit 3; a already has 4, lowering/enabling keeps them
        assertEquals(4, limited.entries.size)
        assertEquals(AddResult.LimitReached, limited.add(song("5"), "a", "A"))
        assertTrue(limited.add(song("5"), "b", "B") is AddResult.Added)
        limited.popNext() // a's first song starts playing: a slot frees at once
        limited.popNext(); limited.popNext()
        assertTrue(limited.add(song("6"), "a", "A") is AddResult.Added)
        settings.setMaxSongsPerGuest(99)
        assertEquals(com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig.FAIR_PLAY_MAX_LIMIT, settings.maxSongsPerGuest.value)
    }

    @Test fun hostAddSkipsLockAndFairPlayButNotOtherChecks() {
        val settings = com.wheelsofsteel.jukebox.Shared.Service.HostSettings()
        val q = QueueManager(settings = settings)
        settings.setFairPlayEnabled(true)
        settings.setMaxSongsPerGuest(1)
        q.setLocked(true)
        assertTrue(q.add(song("1"), "", "Host", byHost = true) is AddResult.Added)
        assertTrue(q.add(song("2"), "", "Host", byHost = true) is AddResult.Added)
        assertEquals(AddResult.Locked, q.add(song("3"), "g", "Guest"))
        assertEquals(AddResult.Duplicate, q.add(song("1"), "", "Host", byHost = true))
        settings.setExplicitFilterEnabled(true)
        assertEquals(AddResult.Explicit, q.add(song("4").copy(explicit = true), "", "Host", byHost = true))
    }

    @Test fun removeByTokenDropsTheirSongsAndVotes() {
        queue.add(song("1"), "gone", "Gone")
        queue.add(song("2"), "stay", "Stay")
        val stay = queue.entries.last().id
        val gone = queue.entries.first().id
        queue.vote(gone, "stay", 1)
        queue.vote(stay, "gone", 1)
        queue.vote(stay, "other", 1)
        assertEquals(1, queue.removeByToken("gone"))
        assertEquals(listOf(stay), queue.entries.map { it.id })
        assertEquals(1, queue.state.value.score(stay)) // only "other" still counts
        assertEquals(0, queue.removeByToken("gone"))
    }
}
