package com.wheelsofsteel.jukebox.Shared.View

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colors of the Modern theme (warm off-white, near-black, one coral accent). Other themes arrive in M5. */
private val ModernColors = lightColorScheme(
    primary = Color(0xFFC03A24),
    onPrimary = Color.White,
    background = Color(0xFFFAF6F0),
    onBackground = Color(0xFF1B1A19),
    surface = Color(0xFFFAF6F0),
    onSurface = Color(0xFF1B1A19),
    outline = Color(0xFF1B1A19),
)

/** Wraps screens in the app theme. */
@Composable
fun JukeboxTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = ModernColors, content = content)
