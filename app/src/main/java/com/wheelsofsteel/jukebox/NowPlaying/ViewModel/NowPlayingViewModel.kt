package com.wheelsofsteel.jukebox.NowPlaying.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.NowPlaying.Model.NowPlayingState
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.Shared.Service.BackgroundImageStore
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.PlaybackManager
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** Drives the now playing section: combines what is playing and the queue into [state], refreshed every second so the progress bar moves. */
class NowPlayingViewModel(
    private val playbackManager: PlaybackManager,
    queueManager: QueueManager,
    settings: HostSettings,
    private val images: BackgroundImageStore,
    now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    /** A tick every second, only collected while the screen is visible (see [SharingStarted.WhileSubscribed]). */
    private val ticks = flow { while (true) { emit(Unit); delay(1000) } }

    /** Observable screen state, like an `@Published` property. */
    val state: StateFlow<NowPlayingState> = combine(playbackManager.state, queueManager.state, ticks) { playing, queue, _ ->
        NowPlayingState.from(playing, queue, now())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NowPlayingState())

    /** What fills the player background. */
    val background: StateFlow<PlayerBackground> = settings.playerBackground

    /** The saved photo for [PlayerBackground.Image], or null; the view asks again whenever the photo's version changes. */
    fun backgroundImage() = images.load()

    /** The YouTube player of [entryId] says it is playing or paused at [positionMs]; late reports for an old song are ignored. */
    fun youTubeState(entryId: String, playing: Boolean, positionMs: Long) = playbackManager.youTubeState(entryId, playing, positionMs)

    /** The YouTube video of [entryId] finished: play the next song (ignored if that song is no longer current). */
    fun youTubeEnded(entryId: String) = playbackManager.songEnded(entryId)

    /** The YouTube video of [entryId] cannot play: skip it and show [notice] to the host. */
    fun youTubeFailed(entryId: String, notice: String) = playbackManager.fail(entryId, notice)

    /** The host left the app: pause YouTube (it may not play in the background). */
    fun appStopped() = playbackManager.pauseIfYouTube()

    /** Host button: pause the song if it plays, resume it if it is paused. */
    fun togglePlay() = playbackManager.setPlaying(!playbackManager.state.value.isPlaying)

    /** Host button: skip to the next song now. */
    fun skip() {
        playbackManager.skip()
    }

    /** The host has read the notice. */
    fun dismissNotice() = playbackManager.clearNotice()
}
