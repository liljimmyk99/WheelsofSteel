package com.wheelsofsteel.jukebox.HostSettings.ViewModel

import androidx.lifecycle.ViewModel
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import kotlinx.coroutines.flow.StateFlow

/** Drives the host's switches: exposes their state and writes changes to [settings]. */
class HostSettingsViewModel(private val settings: HostSettings, private val queueManager: QueueManager) : ViewModel() {
    /** Whether autoplay is on, like an `@Published` property. */
    val autoplayEnabled: StateFlow<Boolean> = settings.autoplayEnabled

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
