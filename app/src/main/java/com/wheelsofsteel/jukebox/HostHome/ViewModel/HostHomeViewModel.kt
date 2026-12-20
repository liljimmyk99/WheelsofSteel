package com.wheelsofsteel.jukebox.HostHome.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.HostHome.Model.HostHomeState
import com.wheelsofsteel.jukebox.Shared.Model.JoinUrl
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Drives the host screen: starts and ends the session and exposes what to display as [state].
 * [currentIpv4] returns the tablet's network address, or null when it has no Wi-Fi or hotspot.
 */
class HostHomeViewModel(
    private val sessionManager: SessionManager,
    private val currentIpv4: () -> String?,
) : ViewModel() {
    private val ip = MutableStateFlow<String?>(null)

    /** Observable screen state, like an `@Published` property. */
    val state: StateFlow<HostHomeState> = combine(sessionManager.session, ip) { session, ip ->
        if (session == null) {
            HostHomeState()
        } else {
            HostHomeState(
                roomCode = session.code,
                joinUrl = ip?.let { JoinUrl.build(it, session.code) },
                joinAddress = ip?.let { JoinUrl.address(it) },
                guestCount = session.guests.size,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HostHomeState())

    /** "Start jukebox": looks up the address first so the QR is complete the moment the code shows. */
    fun startJukebox() {
        refreshNetwork()
        sessionManager.start()
    }

    /** Re-reads the network address; called when the host returns from system settings after turning on a hotspot. */
    fun refreshNetwork() {
        ip.value = currentIpv4()
    }

    /** Ends the session, which invalidates the room code. */
    fun endSession() = sessionManager.end()
}
