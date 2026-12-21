package com.wheelsofsteel.jukebox.Shared.Model

/**
 * Skip by vote: the current song is skipped once the host's share of guests have voted to skip it.
 * Only voters who are still guests count, so a kicked guest's vote is dropped. With no guests nothing skips.
 */
object SkipVote {
    /** Votes needed with [guestCount] guests at [percent]: the share rounded up, never less than 1. */
    fun needed(guestCount: Int, percent: Int): Int = maxOf(1, (guestCount * percent + 99) / 100)

    /** How many of [voters] are still in [guests]. */
    fun count(voters: Set<String>, guests: Set<String>): Int = voters.count { it in guests }

    /** True if enough current guests voted. */
    fun reached(voters: Set<String>, guests: Set<String>, percent: Int): Boolean =
        guests.isNotEmpty() && count(voters, guests) >= needed(guests.size, percent)
}
