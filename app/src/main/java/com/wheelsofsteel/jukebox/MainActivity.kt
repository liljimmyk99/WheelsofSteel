package com.wheelsofsteel.jukebox

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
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
        // The app background is light, so system bar icons must be dark.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Notifications make the foreground-service notice visible; music access lets guests browse and search
        // the tablet's songs. The server runs either way (denied music access just means an empty library).
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
            .launch(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS, android.Manifest.permission.READ_MEDIA_AUDIO))
        val app = application as JukeboxApp
        setContent {
            val hostHomeViewModel = viewModel { HostHomeViewModel(app.sessionManager, app.networkAddressProvider::currentIpv4) }
            val hostQueueViewModel = viewModel { HostQueueViewModel(app.queueManager) }
            val nowPlayingViewModel = viewModel { NowPlayingViewModel(app.playbackManager, app.queueManager) }
            val settingsViewModel = viewModel { HostSettingsViewModel(app.hostSettings, app.queueManager, app.sessionManager) }
            val guestsViewModel = viewModel { HostGuestsViewModel(app.sessionManager, app.queueManager) }
            HostHomeView(hostHomeViewModel, hostQueueViewModel, nowPlayingViewModel, settingsViewModel, guestsViewModel)
        }
    }
}
