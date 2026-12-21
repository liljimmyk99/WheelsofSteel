package com.wheelsofsteel.jukebox.HostSettings.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Drives the host's switches: exposes their state and writes changes to [settings]. */
class HostSettingsViewModel(private val settings: HostSettings, private val queueManager: QueueManager) : ViewModel() {
    /** Whether autoplay is on, like an `@Published` property. */
    val autoplayEnabled: StateFlow<Boolean> = settings.autoplayEnabled

    /** Whether the host locked the queue (guests cannot add songs). */
    val queueLocked: StateFlow<Boolean> = queueManager.state.map { it.locked }
        .stateIn(viewModelScope, SharingStarted.Eagerly, queueManager.state.value.locked)

    /** The host flips the queue lock. */
    fun setQueueLocked(locked: Boolean) = queueManager.setLocked(locked)

    /** Whether the explicit filter is on. */
    val explicitFilterEnabled: StateFlow<Boolean> = settings.explicitFilterEnabled

    /** The host flips the explicit filter; turning it on also removes explicit songs already queued. */
    fun setExplicitFilter(enabled: Boolean) {
        settings.setExplicitFilterEnabled(enabled)
        if (enabled) queueManager.removeBlocked()
    }

    /** The host flips the autoplay switch. */
    fun setAutoplay(enabled: Boolean) = settings.setAutoplayEnabled(enabled)
}
