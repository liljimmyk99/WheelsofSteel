package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.SkipVote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkipVoteTest {
    @Test fun neededRoundsUpAndIsAtLeastOne() {
        assertEquals(1, SkipVote.needed(1, 50))
        assertEquals(2, SkipVote.needed(3, 50)) // 1.5 -> 2
        assertEquals(2, SkipVote.needed(4, 50))
        assertEquals(5, SkipVote.needed(5, 100))
        assertEquals(1, SkipVote.needed(0, 50))
        assertEquals(1, SkipVote.needed(2, 10)) // 0.2 -> 1
    }

    @Test fun reachedAtTheThresholdNotBefore() {
        val guests = setOf("a", "b", "c", "d")
        assertFalse(SkipVote.reached(setOf("a"), guests, 50))
        assertTrue(SkipVote.reached(setOf("a", "b"), guests, 50))
    }

    @Test fun votesFromPeopleWhoLeftAreDropped() {
        assertEquals(1, SkipVote.count(setOf("a", "gone"), setOf("a", "b")))
        assertFalse(SkipVote.reached(setOf("gone"), setOf("a", "b"), 50))
    }

    @Test fun noGuestsNeverSkips() {
        assertFalse(SkipVote.reached(setOf("a"), emptySet(), 50))
    }
}
