package com.wheelsofsteel.jukebox

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wheelsofsteel.jukebox.HostHome.View.HostHomeView
import com.wheelsofsteel.jukebox.HostGuests.ViewModel.HostGuestsViewModel
import com.wheelsofsteel.jukebox.HostHome.ViewModel.HostHomeViewModel
import com.wheelsofsteel.jukebox.HostQueue.ViewModel.HostQueueViewModel
import com.wheelsofsteel.jukebox.HostSettings.ViewModel.HostSettingsViewModel
import com.wheelsofsteel.jukebox.NowPlaying.ViewModel.NowPlayingViewModel

/** Single activity of the host app; it only hosts the Compose screens. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Notifications make the foreground-service notice visible; music access lets guests browse and search
        // the tablet's songs. The server runs either way (denied music access just means an empty library).
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
            .launch(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS, android.Manifest.permission.READ_MEDIA_AUDIO))
        val app = application as JukeboxApp
        setContent {
            val settingsViewModel = viewModel { HostSettingsViewModel(app.hostSettings, app.queueManager, app.sessionManager, app.backgroundImages) }
            // Dark themes need light system bar icons, light themes dark ones.
            val dark = settingsViewModel.theme.collectAsStateWithLifecycle().value.isDark
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            val hostHomeViewModel = viewModel { HostHomeViewModel(app.sessionManager, app.networkAddressProvider::currentIpv4) }
            val hostQueueViewModel = viewModel { HostQueueViewModel(app.queueManager, app.musicSources, app.youTubeLinks) }
            val nowPlayingViewModel = viewModel { NowPlayingViewModel(app.playbackManager, app.queueManager, app.hostSettings, app.backgroundImages) }
            val guestsViewModel = viewModel { HostGuestsViewModel(app.sessionManager, app.queueManager) }
            HostHomeView(hostHomeViewModel, hostQueueViewModel, nowPlayingViewModel, settingsViewModel, guestsViewModel)
        }
    }
}
