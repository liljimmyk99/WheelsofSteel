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
import com.wheelsofsteel.jukebox.HostHome.ViewModel.HostHomeViewModel
import com.wheelsofsteel.jukebox.HostQueue.ViewModel.HostQueueViewModel

/** Single activity of the host app; it only hosts the Compose screens. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app background is light, so system bar icons must be dark.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // The foreground-service notification needs this permission to be visible; the server runs either way.
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
            .launch(android.Manifest.permission.POST_NOTIFICATIONS)
        val app = application as JukeboxApp
        setContent {
            val hostHomeViewModel = viewModel { HostHomeViewModel(app.sessionManager, app.networkAddressProvider::currentIpv4) }
            val hostQueueViewModel = viewModel { HostQueueViewModel(app.queueManager) }
            HostHomeView(hostHomeViewModel, hostQueueViewModel)
        }
    }
}
