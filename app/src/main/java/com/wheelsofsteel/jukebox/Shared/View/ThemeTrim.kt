package com.wheelsofsteel.jukebox.Shared.View

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId

/**
 * Theme decoration along the top edge: a checkerboard band for Retro 1950s, nothing for the others.
 * It is drawn, not a view, so it takes no layout space, has no TalkBack node and never covers the YouTube player (it sits above the content area).
 */
@Composable
fun Modifier.themeTrim(): Modifier {
    if (LocalThemeId.current != ThemeId.RETRO) return this
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat() // draw below the clock and icons
    return drawWithContent {
        drawContent()
        val cell = 8.dp.toPx()
        var x = 0
        while (x * cell < size.width) {
            for (row in 0..1) {
                val dark = (x + row) % 2 == 0
                drawRect(if (dark) Color(0xFF2B1A14) else Color(0xFFF6EBD3), Offset(x * cell, statusBar + row * cell), Size(cell, cell))
            }
            x++
        }
    }
}
