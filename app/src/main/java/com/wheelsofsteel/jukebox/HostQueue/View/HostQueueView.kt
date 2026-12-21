package com.wheelsofsteel.jukebox.HostQueue.View

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.HostQueue.Model.HostQueueState
import com.wheelsofsteel.jukebox.HostQueue.View.components.AddSongDialog.AddSongDialog
import com.wheelsofsteel.jukebox.HostQueue.View.components.QueueRowView
import com.wheelsofsteel.jukebox.HostQueue.ViewModel.HostQueueViewModel
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.OrderMode

/** The host's queue section: wires [HostQueueViewModel] state into the stateless [HostQueueContent]. */
@Composable
fun HostQueueView(viewModel: HostQueueViewModel, modifier: Modifier = Modifier) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    var adding by rememberSaveable { mutableStateOf(false) }
    HostQueueContent(state, viewModel::setByVotes, viewModel::move, viewModel::remove, viewModel::pinToNext, onAddSong = { adding = true }, modifier)
    if (adding) {
        AddSongDialog(
            viewModel.addSong.collectAsStateWithLifecycle().value, viewModel::search, viewModel::addLink, viewModel::add,
            onDismiss = { adding = false; viewModel.resetAddSong() },
        )
    }
}

/** Stateless layout: title with the "Add a song" button, the order-by-votes switch, and the rows. State goes down, events go up. */
@Composable
fun HostQueueContent(state: HostQueueState, onByVotes: (Boolean) -> Unit, onMove: (String, Int) -> Unit, onRemove: (String) -> Unit, onPinToNext: (String) -> Unit, onAddSong: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.queue_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = onAddSong, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.host_add_open)) }
        }
        Row(Modifier.heightIn(min = 48.dp).toggleable(state.mode == OrderMode.BY_VOTES, role = Role.Switch, onValueChange = onByVotes), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(checked = state.mode == OrderMode.BY_VOTES, onCheckedChange = null)
            Text(stringResource(R.string.queue_order_by_votes), Modifier.weight(1f))
        }
        if (state.items.isEmpty()) {
            Text(stringResource(R.string.queue_empty), style = MaterialTheme.typography.bodyLarge)
        } else {
            state.items.forEachIndexed { index, item ->
                QueueRowView(item, index, state.items.lastIndex, onMove = { onMove(item.id, it) }, onRemove = { onRemove(item.id) }, onPinToNext = { onPinToNext(item.id) })
            }
        }
    }
}
