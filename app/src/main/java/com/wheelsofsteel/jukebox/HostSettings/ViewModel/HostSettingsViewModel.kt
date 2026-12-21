package com.wheelsofsteel.jukebox.HostSettings.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import android.net.Uri
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import com.wheelsofsteel.jukebox.Shared.Service.BackgroundImageStore
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Drives the host's switches: exposes their state and writes changes to [settings]. */
class HostSettingsViewModel(private val settings: HostSettings, private val queueManager: QueueManager, private val sessionManager: SessionManager, private val images: BackgroundImageStore) : ViewModel() {
    /** Whether autoplay is on, like an `@Published` property. */
    val autoplayEnabled: StateFlow<Boolean> = settings.autoplayEnabled

    /** Whether the host locked the queue (guests cannot add songs). */
    val queueLocked: StateFlow<Boolean> = queueManager.state.map { it.locked }
        .stateIn(viewModelScope, SharingStarted.Eagerly, queueManager.state.value.locked)

    /** Whether the host locked the room (nobody new can join). */
    val roomLocked: StateFlow<Boolean> = sessionManager.session.map { it?.roomLocked == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** The host flips the room lock. */
    fun setRoomLocked(locked: Boolean) = sessionManager.setRoomLocked(locked)

    /** The host flips the queue lock. */
    fun setQueueLocked(locked: Boolean) = queueManager.setLocked(locked)

    /** Whether the explicit filter is on. */
    val explicitFilterEnabled: StateFlow<Boolean> = settings.explicitFilterEnabled

    /** The host flips the explicit filter; turning it on also removes explicit songs already queued. */
    fun setExplicitFilter(enabled: Boolean) {
        settings.setExplicitFilterEnabled(enabled)
        if (enabled) queueManager.removeBlocked()
    }

    /** Whether the fair-play limit is on. */
    val fairPlayEnabled: StateFlow<Boolean> = settings.fairPlayEnabled

    /** The songs-per-guest number. */
    val maxSongsPerGuest: StateFlow<Int> = settings.maxSongsPerGuest

    /** The host flips the fair-play switch. Songs already queued stay either way. */
    fun setFairPlay(enabled: Boolean) = settings.setFairPlayEnabled(enabled)

    /** The host taps minus or plus ([delta] -1 or 1); the setting keeps the number in range. */
    fun changeMaxSongs(delta: Int) = settings.setMaxSongsPerGuest(settings.maxSongsPerGuest.value + delta)

    /** Whether guests can vote to skip. */
    val skipVoteEnabled: StateFlow<Boolean> = settings.skipVoteEnabled

    /** The share of guests (percent) needed to skip. */
    val skipVotePercent: StateFlow<Int> = settings.skipVotePercent

    /** The host flips skip by vote. */
    fun setSkipVote(enabled: Boolean) = settings.setSkipVoteEnabled(enabled)

    /** The host taps minus or plus ([delta] -1 or 1); moves the share by one step, kept in range by the setting. */
    fun changeSkipPercent(delta: Int) = settings.setSkipVotePercent(settings.skipVotePercent.value + delta * JukeboxConfig.SKIP_VOTE_STEP_PERCENT)

    /** The chosen theme. */
    val theme: StateFlow<ThemeId> = settings.currentTheme

    /** The host picks a theme; the tablet and all guest phones switch at once. */
    fun setTheme(id: ThemeId) = settings.setTheme(id)

    /** What fills the player background. */
    val playerBackground: StateFlow<PlayerBackground> = settings.playerBackground

    /** The host picked a solid color (ARGB). */
    fun setBackgroundColor(argb: Int) = settings.setPlayerBackground(PlayerBackground.Solid(argb))

    /** The host picked a photo: it is copied into the app, then shown. A photo that cannot be read changes nothing. */
    fun setBackgroundPhoto(uri: Uri) {
        if (images.import(uri)) settings.setPlayerBackground(PlayerBackground.Image(System.currentTimeMillis()))
    }

    /** "Reset to theme": back to the theme's own background. */
    fun resetBackground() = settings.setPlayerBackground(PlayerBackground.Theme)

    /** The host flips the autoplay switch. */
    fun setAutoplay(enabled: Boolean) = settings.setAutoplayEnabled(enabled)
}
