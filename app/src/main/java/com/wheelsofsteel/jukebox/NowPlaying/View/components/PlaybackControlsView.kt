package com.wheelsofsteel.jukebox.NowPlaying.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R

/** The host's pause/resume and skip buttons for the song named [title]. Both are at least 48 dp tall and grow with the text size. */
@Composable
fun PlaybackControlsView(title: String, isPlaying: Boolean, onTogglePlay: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val skipLabel = stringResource(R.string.control_skip_description, title)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = onTogglePlay, Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(if (isPlaying) R.string.control_pause else R.string.control_resume))
        }
        OutlinedButton(onClick = onSkip, Modifier.heightIn(min = 48.dp).semantics { contentDescription = skipLabel }) {
            Text(stringResource(R.string.control_skip))
        }
    }
}
