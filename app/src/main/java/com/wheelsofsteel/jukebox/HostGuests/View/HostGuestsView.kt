package com.wheelsofsteel.jukebox.HostGuests.View

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.HostGuests.Model.HostGuestItem
import com.wheelsofsteel.jukebox.HostGuests.Model.HostGuestsState
import com.wheelsofsteel.jukebox.HostGuests.View.components.GuestRowView
import com.wheelsofsteel.jukebox.HostGuests.View.components.KickConfirmDialog
import com.wheelsofsteel.jukebox.HostGuests.ViewModel.HostGuestsViewModel
import com.wheelsofsteel.jukebox.R

/** The host's guest list: wires [HostGuestsViewModel] state into the stateless [HostGuestsContent]. */
@Composable
fun HostGuestsView(viewModel: HostGuestsViewModel, modifier: Modifier = Modifier) {
    HostGuestsContent(viewModel.state.collectAsStateWithLifecycle().value, viewModel::setMuted, viewModel::kick, modifier)
}

/** Stateless layout: title and one row per guest. Kicking asks for confirmation first (local state, like `@State`). */
@Composable
fun HostGuestsContent(state: HostGuestsState, onMute: (String, Boolean) -> Unit, onKick: (String) -> Unit, modifier: Modifier = Modifier) {
    var kicking by remember { mutableStateOf<HostGuestItem?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.guests_title), style = MaterialTheme.typography.headlineSmall)
        if (state.guests.isEmpty()) {
            Text(stringResource(R.string.guests_empty), style = MaterialTheme.typography.bodyLarge)
        }
        state.guests.forEach { guest ->
            GuestRowView(guest, onMute = { onMute(guest.token, !guest.muted) }, onKick = { kicking = guest })
        }
    }
    kicking?.let { guest ->
        KickConfirmDialog(guest.name, onConfirm = { onKick(guest.token); kicking = null }, onDismiss = { kicking = null })
    }
}
