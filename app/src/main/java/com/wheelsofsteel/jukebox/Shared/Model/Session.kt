package com.wheelsofsteel.jukebox.Shared.Model

/** A guest who joined: the only data kept about them is a display name and an opaque token. */
data class Guest(val token: String, val name: String)

/** A running jukebox session. The [code] stops working as soon as the session ends. */
data class Session(val code: String, val guests: List<Guest> = emptyList())

/** Outcome of a guest trying to join. */
sealed interface JoinResult {
    data class Joined(val guest: Guest) : JoinResult
    /** No session is running, or it has ended. */
    data object NoSession : JoinResult
    data object WrongCode : JoinResult
    /** Name was empty after trimming, or longer than [JukeboxConfig.MAX_NAME_LENGTH]. */
    data object InvalidName : JoinResult
    data object Full : JoinResult
}
