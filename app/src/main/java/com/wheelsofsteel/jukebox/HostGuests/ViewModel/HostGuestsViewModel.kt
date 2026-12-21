package com.wheelsofsteel.jukebox.HostGuests.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.HostGuests.Model.HostGuestItem
import com.wheelsofsteel.jukebox.HostGuests.Model.HostGuestsState
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Drives the host's guest list: shows who joined and sends mute and kick to [sessionManager] and [queueManager]. */
class HostGuestsViewModel(private val sessionManager: SessionManager, private val queueManager: QueueManager) : ViewModel() {
    /** Observable screen state, like an `@Published` property. */
    val state: StateFlow<HostGuestsState> = sessionManager.session.map { session ->
        HostGuestsState(session?.guests.orEmpty().map { HostGuestItem(it.token, it.name, it.token in session!!.mutedTokens) })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HostGuestsState())

    /** Host mutes or unmutes the guest [token]. */
    fun setMuted(token: String, muted: Boolean) = sessionManager.setMuted(token, muted)

    /** Host kicks the guest [token]: they are removed and so are all their songs and votes. */
    fun kick(token: String) {
        if (sessionManager.kick(token)) queueManager.removeByToken(token)
    }
}
