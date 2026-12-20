package com.wheelsofsteel.jukebox.HostHome.Model

/** What the host screen shows. [roomCode] is null while no session is running. */
data class HostHomeState(
    val roomCode: String? = null,
    /** Address encoded in the QR code; null if the tablet has no network address yet. */
    val joinUrl: String? = null,
    val guestCount: Int = 0,
) {
    val isHosting: Boolean get() = roomCode != null
}
