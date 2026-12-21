package com.wheelsofsteel.jukebox.HostSettings.ViewModel

import androidx.lifecycle.ViewModel
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import kotlinx.coroutines.flow.StateFlow

/** Drives the host's switches: exposes their state and writes changes to [settings]. */
class HostSettingsViewModel(private val settings: HostSettings) : ViewModel() {
    /** Whether autoplay is on, like an `@Published` property. */
    val autoplayEnabled: StateFlow<Boolean> = settings.autoplayEnabled

    /** The host flips the autoplay switch. */
    fun setAutoplay(enabled: Boolean) = settings.setAutoplayEnabled(enabled)
}
