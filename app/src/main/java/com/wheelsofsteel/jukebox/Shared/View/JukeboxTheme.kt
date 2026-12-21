package com.wheelsofsteel.jukebox.Shared.View

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId

/** The theme in use, so decoration (like [themeTrim]) can react without every screen passing it down. */
val LocalThemeId = compositionLocalOf { ThemeId.DEFAULT }

/** Colors and font files of one theme. [display] styles headings, [body] (bold: [bodyBold]) everything else; fonts live in `assets/guest/fonts` so the guest page shares them. */
private class ThemeLook(val colors: ColorScheme, val display: String, val body: String, val bodyBold: String = body)

private val ModernLook = ThemeLook(
    lightColorScheme(
        primary = Color(0xFFC03A24), onPrimary = Color.White,
        background = Color(0xFFFAF6F0), onBackground = Color(0xFF1B1A19),
        surface = Color(0xFFFAF6F0), onSurface = Color(0xFF1B1A19), outline = Color(0xFF1B1A19),
    ),
    display = "space-grotesk.ttf", body = "inter.ttf",
)

private val RetroLook = ThemeLook(
    lightColorScheme(
        primary = Color(0xFFB3211E), onPrimary = Color.White, // cherry red
        secondary = Color(0xFF1F7A7A), onSecondary = Color.White, // jukebox teal
        background = Color(0xFFF6EBD3), onBackground = Color(0xFF2B1A14), // cream and dark brown
        surface = Color(0xFFF6EBD3), onSurface = Color(0xFF2B1A14), outline = Color(0xFF2B1A14),
    ),
    display = "lobster.ttf", body = "oswald.ttf",
)

private val NeonLook = ThemeLook(
    darkColorScheme(
        primary = Color(0xFF00E5FF), onPrimary = Color(0xFF001018), // glowing cyan
        secondary = Color(0xFFFF3DAD), onSecondary = Color(0xFF1A0010), // hot pink
        background = Color(0xFF0B1026), onBackground = Color(0xFFE8F7FF),
        surface = Color(0xFF0B1026), onSurface = Color(0xFFE8F7FF), outline = Color(0xFF00E5FF),
    ),
    display = "orbitron.ttf", body = "orbitron.ttf",
)

private val VinylLook = ThemeLook(
    darkColorScheme(
        primary = Color(0xFFC9A24B), onPrimary = Color(0xFF1A1405), // brass
        background = Color(0xFF0F1B3D), onBackground = Color(0xFFF3EBDD), // midnight navy
        surface = Color(0xFF0F1B3D), onSurface = Color(0xFFF3EBDD), outline = Color(0xFFC9A24B),
    ),
    display = "dm-serif-display.ttf", body = "dm-sans.ttf",
)

private val CassetteLook = ThemeLook(
    lightColorScheme(
        primary = Color(0xFF7A5C00), onPrimary = Color.White, // dark mustard; tape-label yellow was 1.45:1 as button text on paper
        background = Color(0xFFF2EEE3), onBackground = Color(0xFF25272B), // paper and charcoal
        surface = Color(0xFFF2EEE3), onSurface = Color(0xFF25272B), outline = Color(0xFF25272B),
    ),
    display = "permanent-marker.ttf", body = "space-mono.ttf", bodyBold = "space-mono-bold.ttf",
)

private val TikiLook = ThemeLook(
    lightColorScheme(
        primary = Color(0xFFBC4318), onPrimary = Color.White, // warm orange, darkened for 4.5:1 text
        secondary = Color(0xFF0F6E6E), onSecondary = Color.White, // deep teal
        background = Color(0xFFFBF1DC), onBackground = Color(0xFF0E3B3F),
        surface = Color(0xFFFBF1DC), onSurface = Color(0xFF0E3B3F), outline = Color(0xFF0E3B3F),
    ),
    display = "lilita-one.ttf", body = "nunito.ttf",
)

/** The look of each theme. */
private fun lookFor(theme: ThemeId) = when (theme) {
    ThemeId.MODERN -> ModernLook
    ThemeId.RETRO -> RetroLook
    ThemeId.NEON -> NeonLook
    ThemeId.VINYL -> VinylLook
    ThemeId.CASSETTE -> CassetteLook
    ThemeId.TIKI -> TikiLook
}

/** Regular and bold weights from assets: [path] and [boldPath] (variable fonts use one file and get the matching weight axis). */
@Composable
private fun familyOf(path: String, boldPath: String = path): FontFamily {
    val assets = LocalContext.current.assets
    return remember(path, boldPath) {
        FontFamily(listOf(400 to path, 700 to boldPath).map { (w, file) ->
            Font("guest/fonts/$file", assets, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
        })
    }
}

/** Material typography where headings use [display] and the rest [body]. */
private fun typographyOf(display: FontFamily, body: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.with(family: FontFamily) = copy(fontFamily = family)
    return Typography(
        displayLarge = base.displayLarge.with(display), displayMedium = base.displayMedium.with(display), displaySmall = base.displaySmall.with(display),
        headlineLarge = base.headlineLarge.with(display), headlineMedium = base.headlineMedium.with(display), headlineSmall = base.headlineSmall.with(display),
        titleLarge = base.titleLarge.with(display), titleMedium = base.titleMedium.with(body), titleSmall = base.titleSmall.with(body),
        bodyLarge = base.bodyLarge.with(body), bodyMedium = base.bodyMedium.with(body), bodySmall = base.bodySmall.with(body),
        labelLarge = base.labelLarge.with(body), labelMedium = base.labelMedium.with(body), labelSmall = base.labelSmall.with(body),
    )
}

/** The full color scheme of [theme], including the container slots chips use (kept public to the module so contrast can be unit tested). */
internal fun colorSchemeFor(theme: ThemeId): ColorScheme {
    val c = lookFor(theme).colors
    // Chips, dialogs and other containers use these slots; without this they keep Material's default lavender.
    // Dialogs (surfaceContainerHigh) sit on the background itself: the scrim sets them apart, and a darker
    // tint drops the red text buttons of Modern and Tiki below 4.5:1. Highest is the switch track.
    val tint = lerp(c.background, c.onBackground, 0.08f)
    return c.copy(
        secondaryContainer = lerp(c.background, c.primary, 0.25f), onSecondaryContainer = c.onBackground,
        surfaceVariant = tint, onSurfaceVariant = c.onBackground, outlineVariant = c.outline,
        surfaceContainerLowest = c.background, surfaceContainerLow = c.background, surfaceContainer = c.background,
        surfaceContainerHigh = c.background, surfaceContainerHighest = tint,
    )
}

/** Wraps screens in the chosen [theme]; only colors, type and decoration change, never layout. */
@Composable
fun JukeboxTheme(theme: ThemeId = ThemeId.DEFAULT, content: @Composable () -> Unit) {
    val look = lookFor(theme)
    MaterialTheme(colorScheme = colorSchemeFor(theme), typography = typographyOf(familyOf(look.display), familyOf(look.body, look.bodyBold))) {
        CompositionLocalProvider(LocalThemeId provides theme, content = content)
    }
}
