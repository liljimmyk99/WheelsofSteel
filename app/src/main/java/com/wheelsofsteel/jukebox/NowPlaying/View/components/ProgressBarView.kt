package com.wheelsofsteel.jukebox.NowPlaying.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.NowPlaying.Model.NowPlayingState
import com.wheelsofsteel.jukebox.R

/** Progress bar with elapsed and total time. One TalkBack announcement for the whole row. */
@Composable
fun ProgressBarView(progress: Float, positionMs: Long, durationMs: Long, modifier: Modifier = Modifier) {
    val elapsed = NowPlayingState.clock(positionMs)
    val total = NowPlayingState.clock(durationMs)
    val description = stringResource(R.string.progress_description, elapsed, total)
    // Fixed-width digits so the clock does not jitter as seconds tick.
    val timeStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { progress }, Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f), // neutral, not the Material lavender
            gapSize = 0.dp, drawStopIndicator = {},
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(elapsed, style = timeStyle)
            Text(total, style = timeStyle)
        }
    }
}
