package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.JoinResult
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {
    private var tokenCount = 0
    private val manager = SessionManager(newCode = { "AB3K" }, newToken = { "t${tokenCount++}" })

    @Test fun joinWithoutSessionFails() {
        assertEquals(JoinResult.NoSession, manager.join("AB3K", "Dev"))
    }

    @Test fun startCreatesSessionWithCode() {
        assertEquals("AB3K", manager.start().code)
        assertEquals("AB3K", manager.session.value?.code)
    }

    @Test fun joinTrimsNameAndAcceptsLowercaseCode() {
        manager.start()
        val result = manager.join(" ab3k ", "  Dev ") as JoinResult.Joined
        assertEquals("Dev", result.guest.name)
        assertEquals(1, manager.session.value?.guests?.size)
    }

    @Test fun wrongCodeIsRejected() {
        manager.start()
        assertEquals(JoinResult.WrongCode, manager.join("ZZZZ", "Dev"))
    }

    @Test fun blankOrTooLongNameIsRejected() {
        manager.start()
        assertEquals(JoinResult.InvalidName, manager.join("AB3K", "   "))
        assertEquals(JoinResult.InvalidName, manager.join("AB3K", "x".repeat(JukeboxConfig.MAX_NAME_LENGTH + 1)))
    }

    @Test fun sessionRejectsGuestsOverTheCap() {
        manager.start()
        repeat(JukeboxConfig.MAX_GUESTS) { assertTrue(manager.join("AB3K", "g$it") is JoinResult.Joined) }
        assertEquals(JoinResult.Full, manager.join("AB3K", "one too many"))
    }

    @Test fun endingExpiresCodeAndTokens() {
        manager.start()
        val token = (manager.join("AB3K", "Dev") as JoinResult.Joined).guest.token
        assertTrue(manager.isValidToken(token))
        manager.end()
        assertNull(manager.session.value)
        assertFalse(manager.isValidToken(token))
        assertEquals(JoinResult.NoSession, manager.join("AB3K", "Late"))
    }
}
