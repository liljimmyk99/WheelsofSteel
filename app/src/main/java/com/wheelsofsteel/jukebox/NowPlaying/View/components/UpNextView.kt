package com.wheelsofsteel.jukebox.NowPlaying.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.NowPlaying.Model.UpNextItem
import com.wheelsofsteel.jukebox.R

/** The next songs in play order. Draws nothing when the queue is empty. */
@Composable
fun UpNextView(items: List<UpNextItem>, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.up_next), style = MaterialTheme.typography.titleMedium)
        items.forEach { Text(stringResource(R.string.queue_row_title_artist, it.title, it.artist), style = MaterialTheme.typography.bodyLarge) }
    }
}
