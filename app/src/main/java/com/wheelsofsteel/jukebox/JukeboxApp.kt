package com.wheelsofsteel.jukebox

import android.app.Application
import android.content.Intent
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.Shared.Service.BackgroundImageStore
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.JukeboxForegroundService
import com.wheelsofsteel.jukebox.Shared.Service.LocalMusicSource
import com.wheelsofsteel.jukebox.Shared.Service.MediaStoreLibraryReader
import com.wheelsofsteel.jukebox.Shared.Service.MusicSourceRegistry
import com.wheelsofsteel.jukebox.Shared.Service.NetworkAddressProvider
import com.wheelsofsteel.jukebox.Shared.Service.PlaybackManager
import com.wheelsofsteel.jukebox.Shared.Service.PlaybackService
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.YouTubeLinkResolver
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Application object; holds the app-wide services so the UI and the web server share one session. */
class JukeboxApp : Application() {
    val sessionManager = SessionManager()
    private val prefs by lazy { getSharedPreferences("host", MODE_PRIVATE) }
    val backgroundImages by lazy { BackgroundImageStore(this) }
    val hostSettings by lazy {
        HostSettings(PlayerBackground.decode(prefs.getString(BACKGROUND_KEY, null))) { prefs.edit().putString(BACKGROUND_KEY, it.encode()).apply() }
    }
    val queueManager by lazy { QueueManager(settings = hostSettings) }
    val playbackManager by lazy { PlaybackManager(queueManager, hostSettings) }
    val localMusicSource by lazy { LocalMusicSource(MediaStoreLibraryReader(this)) }
    val musicSources by lazy { MusicSourceRegistry(listOf(localMusicSource)) } // search is local only; YouTube is by pasted link
    /** Resolves pasted YouTube links; null when the build has no API key (local music still works). */
    val youTubeLinks by lazy { BuildConfig.YOUTUBE_API_KEY.takeIf { it.isNotBlank() }?.let { YouTubeLinkResolver(it) } }
    val networkAddressProvider by lazy { NetworkAddressProvider(this) }
    private val scope = MainScope()

    /** Starts the server and playback services while a session is active; when it ends, stops them and wipes the session's data from memory. */
    override fun onCreate() {
        super.onCreate()
        scope.launch {
            sessionManager.session.map { it != null }.distinctUntilChanged().collect { active ->
                val intent = Intent(this@JukeboxApp, JukeboxForegroundService::class.java)
                val playbackIntent = Intent(this@JukeboxApp, PlaybackService::class.java)
                if (active) {
                    startForegroundService(intent)
                    startService(playbackIntent) // Media3 promotes it to foreground once music plays
                } else {
                    stopService(intent)
                    stopService(playbackIntent)
                    playbackManager.stop() // clears now-playing and skip votes
                    queueManager.clear() // queue and votes; guests go with the Session itself
                }
            }
        }
    }

    private companion object { const val BACKGROUND_KEY = "player_background" }
}
