package com.wheelsofsteel.jukebox.Shared.Model

/**
 * A guest who joined: the only data kept about them is a display name and an opaque token, plus the
 * random [deviceId] their browser generated (blank if it sent none). The device id stays on the tablet,
 * is only used to refuse a kicked guest, and is never sent to other guests.
 */
data class Guest(val token: String, val name: String, val deviceId: String = "")

/**
 * A running jukebox session. The [code] stops working as soon as the session ends. [roomLocked] stops new
 * joins (guests already in keep working), [mutedTokens] are guests who may not add or vote, and
 * [kickedDeviceIds] are devices refused on rejoin. All of it is deleted with the session.
 */
data class Session(
    val code: String,
    val guests: List<Guest> = emptyList(),
    val roomLocked: Boolean = false,
    val mutedTokens: Set<String> = emptySet(),
    val kickedDeviceIds: Set<String> = emptySet(),
)

/** Outcome of a guest trying to join. */
sealed interface JoinResult {
    data class Joined(val guest: Guest) : JoinResult
    /** No session is running, or it has ended. */
    data object NoSession : JoinResult
    data object WrongCode : JoinResult
    /** Name was empty after trimming, or longer than [JukeboxConfig.MAX_NAME_LENGTH]. */
    data object InvalidName : JoinResult
    data object Full : JoinResult
    /** The host locked the room, so nobody new can join. */
    data object Locked : JoinResult
    /** The host removed this device from the session. */
    data object Kicked : JoinResult
}
