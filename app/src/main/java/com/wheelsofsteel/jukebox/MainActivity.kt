package com.wheelsofsteel.jukebox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wheelsofsteel.jukebox.HostHome.View.HostHomeView
import com.wheelsofsteel.jukebox.HostHome.ViewModel.HostHomeViewModel

/** Single activity of the host app; it only hosts the Compose screens. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as JukeboxApp
        setContent {
            val hostHomeViewModel = viewModel { HostHomeViewModel(app.sessionManager, app.networkAddressProvider) }
            HostHomeView(hostHomeViewModel)
        }
    }
}
