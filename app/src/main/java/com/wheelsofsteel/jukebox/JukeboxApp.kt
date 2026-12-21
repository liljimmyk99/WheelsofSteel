package com.wheelsofsteel.jukebox

import android.app.Application
import android.content.Intent
import com.wheelsofsteel.jukebox.Shared.Service.JukeboxForegroundService
import com.wheelsofsteel.jukebox.Shared.Service.LocalMusicSource
import com.wheelsofsteel.jukebox.Shared.Service.MediaStoreLibraryReader
import com.wheelsofsteel.jukebox.Shared.Service.MusicSourceRegistry
import com.wheelsofsteel.jukebox.Shared.Service.NetworkAddressProvider
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Application object; holds the app-wide services so the UI and the web server share one session. */
class JukeboxApp : Application() {
    val sessionManager = SessionManager()
    val queueManager = QueueManager()
    val localMusicSource by lazy { LocalMusicSource(MediaStoreLibraryReader(this)) }
    val musicSources by lazy { MusicSourceRegistry(listOf(localMusicSource)) } // YouTube joins in a later PR
    val networkAddressProvider by lazy { NetworkAddressProvider(this) }
    private val scope = MainScope()

    /** Starts the server service while a session is active and stops it when the session ends. */
    override fun onCreate() {
        super.onCreate()
        scope.launch {
            sessionManager.session.map { it != null }.distinctUntilChanged().collect { active ->
                val intent = Intent(this@JukeboxApp, JukeboxForegroundService::class.java)
                if (active) startForegroundService(intent) else stopService(intent)
            }
        }
    }
}
