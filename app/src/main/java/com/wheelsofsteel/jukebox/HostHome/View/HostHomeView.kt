package com.wheelsofsteel.jukebox.HostHome.View

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.HostHome.Model.HostHomeState
import com.wheelsofsteel.jukebox.HostHome.View.components.HostTab
import com.wheelsofsteel.jukebox.HostHome.View.components.HostTabRowView
import com.wheelsofsteel.jukebox.HostHome.View.components.JoinAddressView
import com.wheelsofsteel.jukebox.HostHome.View.components.NetworkGuidanceCard
import com.wheelsofsteel.jukebox.HostHome.View.components.QrCodeView
import com.wheelsofsteel.jukebox.HostHome.View.components.QrZoomDialog
import com.wheelsofsteel.jukebox.HostHome.View.components.RoomCodeView
import com.wheelsofsteel.jukebox.HostHome.ViewModel.HostHomeViewModel
import com.wheelsofsteel.jukebox.HostGuests.View.HostGuestsView
import com.wheelsofsteel.jukebox.HostGuests.ViewModel.HostGuestsViewModel
import com.wheelsofsteel.jukebox.HostQueue.View.HostQueueView
import com.wheelsofsteel.jukebox.HostSettings.View.HostSettingsView
import com.wheelsofsteel.jukebox.HostSettings.ViewModel.HostSettingsViewModel
import com.wheelsofsteel.jukebox.HostQueue.ViewModel.HostQueueViewModel
import com.wheelsofsteel.jukebox.NowPlaying.View.NowPlayingView
import com.wheelsofsteel.jukebox.NowPlaying.ViewModel.NowPlayingViewModel
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.View.JukeboxTheme
import com.wheelsofsteel.jukebox.Shared.View.THEME_TRIM_HEIGHT
import com.wheelsofsteel.jukebox.Shared.View.themeTrim

/** Host landing screen: wires [HostHomeViewModel] state into the stateless [HostHomeContent]. */
@Composable
fun HostHomeView(viewModel: HostHomeViewModel, queueViewModel: HostQueueViewModel, nowPlayingViewModel: NowPlayingViewModel, settingsViewModel: HostSettingsViewModel, guestsViewModel: HostGuestsViewModel) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    KeepScreenOn(state.isHosting)
    // Back from system settings (e.g. after turning on the hotspot): pick up the new address.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (state.needsNetwork) viewModel.refreshNetwork() }
    // No click sounds anywhere on the host screen: they would play over the music on the party speaker.
    JukeboxTheme(settingsViewModel.theme.collectAsStateWithLifecycle().value) { SoundEffectOnInteraction(enabled = false) {
        HostHomeContent(
            state, onStart = viewModel::startJukebox, onEnd = viewModel::endSession,
            nowPlaying = { NowPlayingView(nowPlayingViewModel) },
            queue = { HostQueueView(queueViewModel) },
            guests = { HostGuestsView(guestsViewModel) },
            settings = { HostSettingsView(settingsViewModel) },
        )
    } }
}

/** Width from which the host screen splits into two columns (the Material "expanded" width class). */
private val TWO_COLUMN_MIN_WIDTH = 840.dp

/**
 * Stateless layout: state goes down, button taps go up. While hosting, a wide screen (a tablet) shows
 * [nowPlaying] as the hero on the left and a tabbed column on the right (Join, [queue], [guests], [settings],
 * with the end button under Settings); a narrow screen stacks the same pieces in one column.
 * [nowPlaying], [queue], [guests] and [settings] are slots filled by the caller.
 */
@Composable
fun HostHomeContent(
    state: HostHomeState,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    nowPlaying: @Composable () -> Unit = {},
    queue: @Composable () -> Unit = {},
    guests: @Composable () -> Unit = {},
    settings: @Composable () -> Unit = {},
) {
    Surface(Modifier.fillMaxSize().themeTrim(), color = MaterialTheme.colorScheme.background) {
        if (state.roomCode == null) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(R.string.host_home_title), style = MaterialTheme.typography.displayLarge)
                Button(onClick = onStart, Modifier.heightIn(min = 64.dp)) {
                    Text(stringResource(R.string.start_jukebox), style = MaterialTheme.typography.titleLarge)
                }
            }
        } else {
            BoxWithConstraints(Modifier.safeDrawingPadding().padding(top = THEME_TRIM_HEIGHT)) {
                if (maxWidth >= TWO_COLUMN_MIN_WIDTH) {
                    Row(Modifier.fillMaxSize().padding(32.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                        // Bounded height: the player pins its buttons at the bottom and scrolls the rest itself, so only the right column scrolls.
                        Box(Modifier.weight(1.2f).fillMaxHeight()) { nowPlaying() }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            var selected by rememberSaveable { mutableStateOf(HostTab.Join) }
                            // The tab row stays put; only the selected tab's content scrolls, each from its own top.
                            HostTabRowView(selected, onSelect = { selected = it })
                            // Join fits the height instead of scrolling (its QR shrinks to the space left), so no scroll there.
                            val scroll = if (selected == HostTab.Join) Modifier else Modifier.verticalScroll(key(selected) { rememberScrollState() })
                            Column(
                                Modifier.weight(1f).fillMaxWidth().then(scroll),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
                                when (selected) {
                                    HostTab.Join -> JoinSection(state, fitHeight = true)
                                    HostTab.Queue -> queue()
                                    HostTab.Guests -> guests()
                                    HostTab.Settings -> {
                                        settings()
                                        EndSessionButton(onEnd)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        JoinSection(state)
                        nowPlaying()
                        queue()
                        guests()
                        settings()
                        EndSessionButton(onEnd)
                    }
                }
            }
        }
    }
}

/**
 * Room code, QR code and join address (or the no-network card), and how many guests joined.
 * With [fitHeight] (a bounded, non-scrolling parent) the QR shrinks to the height left so nothing scrolls.
 * Tapping the QR opens it full screen.
 */
@Composable
private fun JoinSection(state: HostHomeState, fitHeight: Boolean = false) {
    var qrZoomed by remember { mutableStateOf(false) }
    Column(
        if (fitHeight) Modifier.fillMaxHeight() else Modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        RoomCodeView(state.roomCode.orEmpty())
        if (state.joinUrl != null && state.joinAddress != null) {
            val description = stringResource(R.string.qr_description, state.roomCode.orEmpty())
            val fit = if (fitHeight) Modifier.weight(1f, fill = false).sizeIn(maxWidth = 240.dp, maxHeight = 240.dp).aspectRatio(1f) else Modifier
            QrCodeView(
                state.joinUrl, description,
                fit.clickable(onClickLabel = stringResource(R.string.qr_enlarge)) { qrZoomed = true },
            )
            if (qrZoomed) QrZoomDialog(state.joinUrl, description, onDismiss = { qrZoomed = false })
            JoinAddressView(state.joinAddress)
        } else {
            NetworkGuidanceCard()
        }
        Text(
            pluralStringResource(R.plurals.guest_count, state.guestCount, state.guestCount),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** The quiet "End session" button at the bottom of the host screen. */
@Composable
private fun EndSessionButton(onEnd: () -> Unit) {
    OutlinedButton(onClick = onEnd, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.end_session)) }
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
