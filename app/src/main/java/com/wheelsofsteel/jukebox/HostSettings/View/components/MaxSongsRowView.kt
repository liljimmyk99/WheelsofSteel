package com.wheelsofsteel.jukebox.HostSettings.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig

/** The songs-per-guest number with minus and plus buttons (48 dp each); a button is disabled at the end of the allowed range. */
@Composable
fun MaxSongsRowView(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val lessLabel = stringResource(R.string.settings_max_songs_less)
    val moreLabel = stringResource(R.string.settings_max_songs_more)
    Row(modifier.heightIn(min = 48.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { onChange(-1) }, enabled = value > JukeboxConfig.FAIR_PLAY_MIN_LIMIT, modifier = Modifier.size(48.dp).semantics { contentDescription = lessLabel }, contentPadding = PaddingValues(0.dp)) {
            Text("\u2212", style = MaterialTheme.typography.titleLarge) // minus sign
        }
        Text(stringResource(R.string.settings_max_songs, value), style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = { onChange(1) }, enabled = value < JukeboxConfig.FAIR_PLAY_MAX_LIMIT, modifier = Modifier.size(48.dp).semantics { contentDescription = moreLabel }, contentPadding = PaddingValues(0.dp)) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
