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

    private fun joined(name: String, device: String = "") = (manager.join("AB3K", name, device) as JoinResult.Joined).guest

    @Test fun kickRemovesGuestAndRefusesTheSameDevice() {
        manager.start()
        val guest = joined("Dev", "dev-1")
        assertTrue(manager.kick(guest.token))
        assertFalse(manager.isValidToken(guest.token))
        assertEquals(JoinResult.Kicked, manager.join("AB3K", "Other name", "dev-1"))
        assertTrue(manager.join("AB3K", "Sam", "dev-2") is JoinResult.Joined)
        assertFalse(manager.kick("nobody"))
    }

    @Test fun kickWithoutDeviceIdCannotBeMatched() {
        manager.start()
        manager.kick(joined("Dev").token)
        assertTrue(manager.join("AB3K", "Dev") is JoinResult.Joined)
    }

    @Test fun lockedRoomRefusesNewJoinsButKeepsGuests() {
        manager.start()
        val guest = joined("Dev")
        manager.setRoomLocked(true)
        assertEquals(JoinResult.Locked, manager.join("AB3K", "Sam"))
        assertTrue(manager.isValidToken(guest.token))
        manager.setRoomLocked(false)
        assertTrue(manager.join("AB3K", "Sam") is JoinResult.Joined)
    }

    @Test fun muteAndUnmute() {
        manager.start()
        val guest = joined("Dev")
        manager.setMuted(guest.token, true)
        assertTrue(manager.isMuted(guest.token))
        manager.setMuted(guest.token, false)
        assertFalse(manager.isMuted(guest.token))
    }

    @Test fun newSessionForgetsKicksAndLock() {
        manager.start()
        manager.kick(joined("Dev", "dev-1").token)
        manager.setRoomLocked(true)
        manager.start()
        assertTrue(manager.join("AB3K", "Dev", "dev-1") is JoinResult.Joined)
    }
}
