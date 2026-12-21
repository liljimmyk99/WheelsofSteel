package com.wheelsofsteel.jukebox.NowPlaying.View.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** A record with a coloured label, shown when a song has no album art. Static, decorative. */
@Composable
fun VinylPlaceholderView(modifier: Modifier = Modifier) {
    val disc = MaterialTheme.colorScheme.onBackground
    val label = MaterialTheme.colorScheme.primary
    val hole = MaterialTheme.colorScheme.background
    Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(disc, r)
            (1..5).forEach { drawCircle(Color.White.copy(alpha = 0.07f), r * (0.96f - it * 0.1f), style = Stroke(1.dp.toPx())) }
            drawCircle(label, r * 0.34f)
            drawCircle(hole, r * 0.04f)
        }
    }
}
