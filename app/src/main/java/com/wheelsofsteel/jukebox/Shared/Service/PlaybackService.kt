package com.wheelsofsteel.jukebox.Shared.Service

import android.content.ContentUris
import android.provider.MediaStore
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.wheelsofsteel.jukebox.JukeboxApp
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.PlayerPlaylist
import com.wheelsofsteel.jukebox.Shared.Model.QueueEntry
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Plays the tablet's own songs with Media3 in a background service, so music keeps going with the screen
 * off or the app in the background. Its [MediaSession] gives the notification and lock-screen controls.
 *
 * [PlaybackManager] decides *what* plays; this service only follows it. The player holds the current
 * song plus, when it is also local, the next one already loaded, so songs change without a gap.
 * YouTube songs are not played here (they need the on-screen player), the player just stays empty.
 */
class PlaybackService : MediaSessionService() {
    // Main, not Main.immediate: a collector must not run in the middle of PlaybackManager.advance (queue already
    // popped, now playing not yet updated), or syncPlayer reloads the old song and the queue skips twice (issue #74).
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var manager: PlaybackManager

    override fun onCreate() {
        super.onCreate()
        manager = (application as JukeboxApp).playbackManager
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).setUsage(C.USAGE_MEDIA).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL) // keeps the CPU awake for local files through Doze
            .build()
        player.addListener(listener)
        session = MediaSession.Builder(this, player).setCallback(trustedControllersOnly).build()
        val app = application as JukeboxApp
        val autoplay = ShuffleLibraryAutoplay(app.localMusicSource, allowed = { !app.queueManager.blocks(it) })
        scope.launch { app.queueManager.state.collect { manager.startIfIdle(); syncPlayer() } } // also reloads the preloaded next song
        // Queue ran out (or the session just started with nothing queued): fill the silence from the library.
        // Also runs while a song plays, to pick the next autoplay song ahead so the screen never drops to "nothing playing" in between.
        scope.launch { combine(manager.state, app.queueManager.state, app.hostSettings.autoplayEnabled) { _, _, _ -> }.collectLatest { manager.autoplayIfIdle(autoplay) } }
        scope.launch { manager.state.collect { syncPlayer() } }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        session?.release()
        player.release()
        session = null
        super.onDestroy()
    }

    /** Makes the player match the manager: current song loaded, next local song queued behind it, play/pause the same. */
    private fun syncPlayer() {
        val state = manager.state.value
        val current = state.entry?.takeIf { it.song.source == SongSource.LOCAL }
        if (current == null) {
            if (player.mediaItemCount > 0) player.clearMediaItems()
            return
        }
        // The id comes from a guest's request; a MediaStore id is a number, anything else cannot play.
        if (current.song.sourceId.toLongOrNull() == null) {
            manager.fail(current.id, getString(R.string.playback_failed, current.song.title))
            return
        }
        if (player.currentMediaItem?.mediaId != current.id) {
            player.setMediaItem(mediaItem(current))
            player.prepare()
        }
        // Keep exactly one item after the current one: the next song, if it is local.
        val next = manager.peekNext()?.takeIf { it.song.source == SongSource.LOCAL && it.song.sourceId.toLongOrNull() != null }
        PlayerPlaylist.keepOnlyNext(playerPlaylist(next), next?.id)
        if (player.playWhenReady != state.isPlaying) player.playWhenReady = state.isPlaying
    }

    // Lets the pure PlayerPlaylist logic edit the ExoPlayer list; [next] is the only entry it ever adds.
    private fun playerPlaylist(next: QueueEntry?) = object : PlayerPlaylist.Playlist {
        override val ids get() = List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId }
        override val currentIndex get() = player.currentMediaItemIndex
        override fun remove(from: Int, to: Int) = player.removeMediaItems(from, to)
        override fun add(id: String) { if (next?.id == id) player.addMediaItem(mediaItem(next)) }
    }

    private fun mediaItem(entry: QueueEntry): MediaItem = MediaItem.Builder()
        .setMediaId(entry.id)
        .setUri(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, entry.song.sourceId.toLong()))
        .setMediaMetadata(MediaMetadata.Builder().setTitle(entry.song.title).setArtist(entry.song.artist).build())
        .build()

    /** Only this app and the system (notification, lock screen, Bluetooth) may control playback, not other apps. */
    private val trustedControllersOnly = object : MediaSession.Callback {
        @androidx.annotation.OptIn(UnstableApi::class) // ControllerInfo.isTrusted has no stable replacement
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
            if (controller.packageName == packageName || controller.isTrusted) {
                MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
            } else {
                MediaSession.ConnectionResult.reject()
            }
    }

    private val listener = object : Player.Listener {
        /** The player moved on by itself (or the notification's skip button): tell the manager, which pops the queue. */
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Only a real move on (song ended, or skip from the notification); our own list edits must not pop the queue.
            val movedOn = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
            if (movedOn && mediaItem != null && mediaItem.mediaId != manager.state.value.entry?.id) {
                manager.advance()
                syncPlayer() // the queue may have changed since the next song was loaded
            }
        }

        /** Pause/resume from the lock screen or notification, or the system pausing us (audio focus lost, speaker unplugged). */
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            // Local logcat only, so an unexpected pause names its cause (issue #76). Reasons: 1 tap or controller,
            // 2 audio focus lost, 3 headphones or speaker disconnected, 4 remote, 5 end of item.
            if (!playWhenReady) Log.i(TAG, "Player paused, reason $reason")
            if (player.mediaItemCount > 0) manager.setPlaying(playWhenReady)
        }

        override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) manager.reportProgress(newPosition.positionMs)
        }

        /**
         * The last loaded song finished: move on (to the next queued song, or idle). Emptying the player when a
         * YouTube song starts also ends it, with no item left; songEnded ignores that.
         */
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) {
                manager.songEnded(player.currentMediaItem?.mediaId)
                syncPlayer()
            }
        }

        /** A file that will not play (deleted, no permission): skip it and tell the host. */
        override fun onPlayerError(error: PlaybackException) {
            manager.state.value.entry?.let { manager.fail(it.id, getString(R.string.playback_failed, it.song.title)) }
            syncPlayer()
        }
    }

    private companion object { const val TAG = "JukeboxPlayback" }
}
