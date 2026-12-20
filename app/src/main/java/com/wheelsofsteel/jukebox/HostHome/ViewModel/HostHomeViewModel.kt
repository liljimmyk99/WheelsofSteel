package com.wheelsofsteel.jukebox.HostHome.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.HostHome.Model.HostHomeState
import com.wheelsofsteel.jukebox.Shared.Model.JoinUrl
import com.wheelsofsteel.jukebox.Shared.Service.NetworkAddressProvider
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Drives the host screen: starts and ends the session and exposes what to display as [state]. */
class HostHomeViewModel(
    private val sessionManager: SessionManager,
    private val addressProvider: NetworkAddressProvider,
) : ViewModel() {
    private val joinHost = MutableStateFlow<String?>(null)

    /** Observable screen state, like an `@Published` property. */
    val state: StateFlow<HostHomeState> = combine(sessionManager.session, joinHost) { session, ip ->
        if (session == null) {
            HostHomeState()
        } else {
            HostHomeState(session.code, ip?.let { JoinUrl.build(it, session.code) }, session.guests.size)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HostHomeState())

    /** "Start jukebox": looks up the address first so the QR is complete the moment the code shows. */
    fun startJukebox() {
        joinHost.value = addressProvider.currentIpv4()
        sessionManager.start()
    }

    /** Ends the session, which invalidates the room code. */
    fun endSession() = sessionManager.end()
}
