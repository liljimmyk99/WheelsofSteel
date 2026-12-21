package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The host's switches. Kept in memory for now (they reset when the app restarts). */
class HostSettings {
    private val autoplay = MutableStateFlow(JukeboxConfig.AUTOPLAY_DEFAULT)

    /** Play songs from the tablet's library when the queue runs out. */
    val autoplayEnabled: StateFlow<Boolean> = autoplay

    /** Turns autoplay on or off. */
    fun setAutoplayEnabled(enabled: Boolean) { autoplay.value = enabled }

    private val explicitFilter = MutableStateFlow(JukeboxConfig.EXPLICIT_FILTER_DEFAULT)

    /** Block explicit songs from search, the queue and autoplay (best effort, see `ExplicitFilter`). */
    val explicitFilterEnabled: StateFlow<Boolean> = explicitFilter

    /** Turns the explicit filter on or off. */
    fun setExplicitFilterEnabled(enabled: Boolean) { explicitFilter.value = enabled }
}
