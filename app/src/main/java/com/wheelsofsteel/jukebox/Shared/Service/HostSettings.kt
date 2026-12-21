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

    private val fairPlay = MutableStateFlow(JukeboxConfig.FAIR_PLAY_ENABLED_DEFAULT)

    /** Cap how many songs one guest can have queued (see `FairPlay`). */
    val fairPlayEnabled: StateFlow<Boolean> = fairPlay

    /** Turns the fair-play limit on or off. */
    fun setFairPlayEnabled(enabled: Boolean) { fairPlay.value = enabled }

    private val maxSongs = MutableStateFlow(JukeboxConfig.FAIR_PLAY_DEFAULT_LIMIT)

    /** The number of songs per guest used while the limit is on. */
    val maxSongsPerGuest: StateFlow<Int> = maxSongs

    /** Sets the per-guest limit, kept within the allowed range. */
    fun setMaxSongsPerGuest(value: Int) { maxSongs.value = value.coerceIn(JukeboxConfig.FAIR_PLAY_MIN_LIMIT, JukeboxConfig.FAIR_PLAY_MAX_LIMIT) }
}
