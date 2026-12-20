package com.wheelsofsteel.jukebox.Shared.Service

import java.time.LocalDate

/**
 * Counts API quota units spent today and refuses to go over [dailyLimit], so the shared YouTube key is not
 * burned by a busy party. Resets each calendar day (YouTube resets at midnight Pacific; local time is close enough). In memory only.
 */
class QuotaGuard(private val dailyLimit: Int, private val today: () -> LocalDate = LocalDate::now) {
    private var day = today()
    private var used = 0

    /** Spends [units] if they fit in today's budget and returns true; otherwise spends nothing and returns false. */
    @Synchronized
    fun tryCharge(units: Int): Boolean {
        val now = today()
        if (now != day) { day = now; used = 0 }
        if (used + units > dailyLimit) return false
        used += units
        return true
    }
}
