package com.wheelsofsteel.jukebox.HostQueue.View.components.AddSongDialog.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.Song

/** One library search result: "title · artist" and an Add button. */
@Composable
fun SongResultRowView(song: Song, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val addLabel = stringResource(R.string.host_add_song_description, song.title)
    Row(modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.queue_row_title_artist, song.title, song.artist),
            Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = addLabel }) {
            Text(stringResource(R.string.host_add_song), maxLines = 1)
        }
    }
}
