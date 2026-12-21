package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.RetentionPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetentionPolicyTest {
    private var clock = 1_000L
    private val policy = RetentionPolicy { clock }

    @Test fun keptJustBeforeTwentyFourHours() {
        clock = 1_000L + RetentionPolicy.RETENTION_MS - 1
        assertFalse(policy.isExpired(1_000L))
    }

    @Test fun expiredAtTwentyFourHours() {
        clock = 1_000L + RetentionPolicy.RETENTION_MS
        assertTrue(policy.isExpired(1_000L))
    }
}
