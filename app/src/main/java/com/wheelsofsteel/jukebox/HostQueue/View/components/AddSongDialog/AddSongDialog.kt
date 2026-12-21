package com.wheelsofsteel.jukebox.HostQueue.View.components.AddSongDialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.HostQueue.Model.HostAddSongState
import com.wheelsofsteel.jukebox.HostQueue.View.components.AddSongDialog.components.SongResultRowView
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.Song

/**
 * The host's "Add a song" dialog: search the tablet library and add a result, or paste a YouTube link.
 * Stateless apart from the two text fields; [state] comes down, events go up.
 */
@Composable
fun AddSongDialog(state: HostAddSongState, onSearch: (String) -> Unit, onAddLink: (String) -> Unit, onAdd: (Song) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var link by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.host_add_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        query, { query = it }, Modifier.weight(1f), singleLine = true,
                        label = { Text(stringResource(R.string.host_add_search_label)) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    )
                    OutlinedButton(onClick = { onSearch(query) }, enabled = !state.busy, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.host_add_search))
                    }
                }
                state.results.forEach { song -> SongResultRowView(song, onAdd = { onAdd(song) }) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        link, { link = it }, Modifier.weight(1f), singleLine = true,
                        label = { Text(stringResource(R.string.host_add_link_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onAddLink(link) }),
                    )
                    OutlinedButton(onClick = { onAddLink(link) }, enabled = !state.busy && link.isNotBlank(), modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.host_add_link_button))
                    }
                }
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                // Live region so TalkBack reads "Added to the queue." and errors without moving focus.
                state.message?.let {
                    Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.host_add_close)) } },
    )
}
