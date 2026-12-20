package com.wheelsofsteel.jukebox.HostHome.Model

/** What the host screen shows. [roomCode] is null while no session is running. */
data class HostHomeState(
    val roomCode: String? = null,
    /** Address encoded in the QR code; null if the tablet has no network address yet. */
    val joinUrl: String? = null,
    /** Short address guests can type (e.g. `192.168.1.20:8080`); null when there is no network. */
    val joinAddress: String? = null,
    val guestCount: Int = 0,
) {
    val isHosting: Boolean get() = roomCode != null

    /** True while hosting with no Wi-Fi or hotspot address, so the host needs guidance. */
    val needsNetwork: Boolean get() = isHosting && joinUrl == null
}
