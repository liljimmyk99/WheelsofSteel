package com.wheelsofsteel.jukebox.NowPlaying.View.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.Shared.Model.Contrast
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground

/**
 * Draws the player's [background] behind [content]. A solid color or photo replaces only the background: text and controls
 * switch to white or black for 4.5:1 contrast, and a photo gets a dimming layer. Both sit behind [content], so nothing is
 * ever drawn over the YouTube player. With [PlayerBackground.Theme] the panel is transparent and the theme shows through.
 */
@Composable
fun PlayerBackgroundView(background: PlayerBackground, image: ImageBitmap?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val fill: Color? = when (background) {
        is PlayerBackground.Solid -> Color(background.argb)
        is PlayerBackground.Image -> Color.Black // text is judged against the dimmed photo, whose brightest pixel is gray 40%
        PlayerBackground.Theme -> null
    }
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
        if (background is PlayerBackground.Solid) Box(Modifier.matchParentSize().background(fill!!))
        if (background is PlayerBackground.Image) {
            if (image != null) Image(image, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = JukeboxConfig.IMAGE_DIM_ALPHA)))
        }
        val colors = MaterialTheme.colorScheme
        var textColor = LocalContentColor.current
        val scheme = if (fill == null) colors else {
            val worstBackground = if (background is PlayerBackground.Image) Contrast.brightestUnderDim(JukeboxConfig.IMAGE_DIM_ALPHA) else fill.toArgb()
            val text = Color(Contrast.textOn(worstBackground))
            textColor = text // Text() takes its color from LocalContentColor (set by the Surface), not from the scheme
            colors.copy(onBackground = text, onSurface = text, primary = text, onPrimary = fill, outline = text, outlineVariant = text)
        }
        MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography) {
            CompositionLocalProvider(LocalContentColor provides textColor) { Box(Modifier.padding(16.dp)) { content() } }
        }
    }
}
