package com.wheelsofsteel.jukebox.Shared.View

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId

/** Colors of the Modern theme (warm off-white, near-black, one coral accent). */
private val ModernColors = lightColorScheme(
    primary = Color(0xFFC03A24),
    onPrimary = Color.White,
    background = Color(0xFFFAF6F0),
    onBackground = Color(0xFF1B1A19),
    surface = Color(0xFFFAF6F0),
    onSurface = Color(0xFF1B1A19),
    outline = Color(0xFF1B1A19),
)

/** The look of each theme. Themes without their own look yet fall back to Modern (see M5 issues #23 and #24). */
private fun colorsFor(theme: ThemeId) = when (theme) {
    ThemeId.MODERN -> ModernColors
    else -> ModernColors
}

/** Wraps screens in the chosen [theme]; only colors change, never layout. */
@Composable
fun JukeboxTheme(theme: ThemeId = ThemeId.DEFAULT, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colorsFor(theme), content = content)
