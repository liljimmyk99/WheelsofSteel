package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.Guest
import com.wheelsofsteel.jukebox.Shared.Model.JoinResult
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.RoomCodeGenerator
import com.wheelsofsteel.jukebox.Shared.Model.Session
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Owns the one running session (the tablet is the single source of truth).
 *
 * Lifecycle: no session (`session.value == null`) -> [start] -> active -> [end] -> null again.
 * Ending clears the code, so it can no longer be used to join. All calls are thread-safe because
 * the web server calls [join] from its own threads.
 */
class SessionManager(
    private val newCode: () -> String = { RoomCodeGenerator.generate() },
    private val newToken: () -> String = ::randomToken,
) {
    private val state = MutableStateFlow<Session?>(null)

    /** The active session, or null when none is running. Observe it like an `@Published` value. */
    val session: StateFlow<Session?> = state

    /** Starts a new session (ending any running one) and returns it. */
    @Synchronized
    fun start(): Session = Session(code = newCode()).also { state.value = it }

    /** Ends the session and invalidates its room code and guest tokens. */
    @Synchronized
    fun end() {
        state.value = null
    }

    /** Validates a join request and, if allowed, adds the guest. Name rules live here, not in the UI. */
    @Synchronized
    fun join(code: String, displayName: String, deviceId: String = ""): JoinResult {
        val current = state.value ?: return JoinResult.NoSession
        if (RoomCodeGenerator.normalize(code) != current.code) return JoinResult.WrongCode
        // Kicked wins over locked so a removed guest is told why; a blank device id can never match.
        if (deviceId.isNotBlank() && deviceId in current.kickedDeviceIds) return JoinResult.Kicked
        if (current.roomLocked) return JoinResult.Locked
        val name = displayName.trim()
        if (name.isEmpty() || name.length > JukeboxConfig.MAX_NAME_LENGTH) return JoinResult.InvalidName
        if (current.guests.size >= JukeboxConfig.MAX_GUESTS) return JoinResult.Full
        val guest = Guest(newToken(), name, deviceId.trim().take(JukeboxConfig.MAX_DEVICE_ID_LENGTH))
        state.value = current.copy(guests = current.guests + guest)
        return JoinResult.Joined(guest)
    }

    /**
     * Host removes a guest: their token stops working and their device id is remembered so the same
     * device cannot rejoin this session. Returns false if no such guest. Their songs are removed by the caller (see `QueueManager.removeByToken`).
     */
    @Synchronized
    fun kick(token: String): Boolean {
        val current = state.value ?: return false
        val guest = current.guests.firstOrNull { it.token == token } ?: return false
        state.value = current.copy(
            guests = current.guests - guest,
            mutedTokens = current.mutedTokens - token,
            kickedDeviceIds = if (guest.deviceId.isBlank()) current.kickedDeviceIds else current.kickedDeviceIds + guest.deviceId,
        )
        return true
    }

    /** Host mutes or unmutes a guest: a muted guest stays in but cannot add songs or vote. */
    @Synchronized
    fun setMuted(token: String, muted: Boolean) {
        val current = state.value ?: return
        if (current.guests.none { it.token == token }) return
        state.value = current.copy(mutedTokens = if (muted) current.mutedTokens + token else current.mutedTokens - token)
    }

    /** True if the host muted [token]. */
    fun isMuted(token: String): Boolean = state.value?.mutedTokens?.contains(token) == true

    /** Host locks or unlocks the room: while locked, [join] answers [JoinResult.Locked]; guests already in are not affected. */
    @Synchronized
    fun setRoomLocked(locked: Boolean) {
        state.value = state.value?.copy(roomLocked = locked) ?: return
    }

    /** True if [token] belongs to a guest of the running session (used to authorise the WebSocket). */
    fun isValidToken(token: String): Boolean = state.value?.guests?.any { it.token == token } == true

    /** The guest who owns [token], or null. Used to stamp who added a song. */
    fun guestFor(token: String): Guest? = state.value?.guests?.firstOrNull { it.token == token }

    private companion object {
        private val random = SecureRandom()

        /** 128-bit random hex token. */
        fun randomToken(): String = ByteArray(16).also(random::nextBytes).joinToString("") { "%02x".format(it) }
    }
}
