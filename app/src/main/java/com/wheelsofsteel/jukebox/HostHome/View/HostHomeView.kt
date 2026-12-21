package com.wheelsofsteel.jukebox.HostHome.View

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.HostHome.Model.HostHomeState
import com.wheelsofsteel.jukebox.HostHome.View.components.JoinAddressView
import com.wheelsofsteel.jukebox.HostHome.View.components.NetworkGuidanceCard
import com.wheelsofsteel.jukebox.HostHome.View.components.QrCodeView
import com.wheelsofsteel.jukebox.HostHome.View.components.RoomCodeView
import com.wheelsofsteel.jukebox.HostHome.ViewModel.HostHomeViewModel
import com.wheelsofsteel.jukebox.HostQueue.View.HostQueueView
import com.wheelsofsteel.jukebox.HostSettings.View.HostSettingsView
import com.wheelsofsteel.jukebox.HostSettings.ViewModel.HostSettingsViewModel
import com.wheelsofsteel.jukebox.HostQueue.ViewModel.HostQueueViewModel
import com.wheelsofsteel.jukebox.NowPlaying.View.NowPlayingView
import com.wheelsofsteel.jukebox.NowPlaying.ViewModel.NowPlayingViewModel
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.View.JukeboxTheme

/** Host landing screen: wires [HostHomeViewModel] state into the stateless [HostHomeContent]. */
@Composable
fun HostHomeView(viewModel: HostHomeViewModel, queueViewModel: HostQueueViewModel, nowPlayingViewModel: NowPlayingViewModel, settingsViewModel: HostSettingsViewModel) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    KeepScreenOn(state.isHosting)
    // Back from system settings (e.g. after turning on the hotspot): pick up the new address.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (state.needsNetwork) viewModel.refreshNetwork() }
    JukeboxTheme {
        HostHomeContent(state, onStart = viewModel::startJukebox, onEnd = viewModel::endSession) {
            NowPlayingView(nowPlayingViewModel)
            HostQueueView(queueViewModel)
            HostSettingsView(settingsViewModel)
        }
    }
}

/** Stateless layout: state goes down, button taps go up. [queue] is the now playing and queue sections, shown while hosting. */
@Composable
fun HostHomeContent(state: HostHomeState, onStart: () -> Unit, onEnd: () -> Unit, queue: @Composable () -> Unit = {}) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            if (state.roomCode == null) {
                Text(stringResource(R.string.host_home_title), style = MaterialTheme.typography.displayLarge)
                Button(onClick = onStart, Modifier.heightIn(min = 64.dp)) {
                    Text(stringResource(R.string.start_jukebox), style = MaterialTheme.typography.titleLarge)
                }
            } else {
                RoomCodeView(state.roomCode)
                if (state.joinUrl != null && state.joinAddress != null) {
                    QrCodeView(state.joinUrl, stringResource(R.string.qr_description, state.roomCode))
                    JoinAddressView(state.joinAddress)
                } else {
                    NetworkGuidanceCard()
                }
                Text(
                    pluralStringResource(R.plurals.guest_count, state.guestCount, state.guestCount),
                    style = MaterialTheme.typography.titleMedium,
                )
                queue()
                OutlinedButton(onClick = onEnd, Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.end_session))
                }
            }
        }
    }
}

/** Keeps the tablet awake while hosting (YouTube needs the screen on; spec: hard rules). */
@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
