package com.wheelsofsteel.jukebox.Shared.View

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId

/** The theme in use, so decoration (like [themeTrim]) can react without every screen passing it down. */
val LocalThemeId = compositionLocalOf { ThemeId.DEFAULT }

/** Colors and font files of one theme. [display] styles headings, [body] everything else; fonts live in `assets/guest/fonts` so the guest page shares them. */
private class ThemeLook(val colors: ColorScheme, val display: String, val body: String)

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

/** The look of each theme. Themes without their own look yet fall back to Modern (see M5 issue #24). */
private fun lookFor(theme: ThemeId) = when (theme) {
    ThemeId.RETRO -> RetroLook
    else -> ModernLook
}

/** Regular and bold weights of the font file [path] in assets (variable fonts get the matching weight axis). */
@Composable
private fun familyOf(path: String): FontFamily {
    val assets = LocalContext.current.assets
    return remember(path) {
        FontFamily(listOf(400, 700).map { w ->
            Font("guest/fonts/$path", assets, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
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

/** Wraps screens in the chosen [theme]; only colors, type and decoration change, never layout. */
@Composable
fun JukeboxTheme(theme: ThemeId = ThemeId.DEFAULT, content: @Composable () -> Unit) {
    val look = lookFor(theme)
    MaterialTheme(colorScheme = look.colors, typography = typographyOf(familyOf(look.display), familyOf(look.body))) {
        CompositionLocalProvider(LocalThemeId provides theme, content = content)
    }
}
