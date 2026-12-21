package com.wheelsofsteel.jukebox.Shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import com.wheelsofsteel.jukebox.Shared.View.colorSchemeFor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.2 AA contrast for every theme: 4.5:1 for text pairs, 3:1 for UI outlines. */
class ThemeContrastTest {
    /** WCAG contrast ratio between two opaque colors. */
    private fun ratio(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun everyThemeMeetsAa() {
        val failures = mutableListOf<String>()
        ThemeId.entries.forEach { theme ->
            val c = colorSchemeFor(theme)
            val helpText = c.onBackground.copy(alpha = 0.72f).compositeOver(c.background) // SwitchRowView help line
            listOf(
                Triple("onBackground/background", c.onBackground to c.background, 4.5),
                Triple("onSurface/surface", c.onSurface to c.surface, 4.5),
                Triple("help text/background", helpText to c.background, 4.5),
                Triple("onPrimary/primary (buttons)", c.onPrimary to c.primary, 4.5),
                Triple("primary/background (outlined and text buttons)", c.primary to c.background, 4.5),
                Triple("onSecondary/secondary", c.onSecondary to c.secondary, 4.5),
                Triple("onSecondaryContainer/secondaryContainer (chips)", c.onSecondaryContainer to c.secondaryContainer, 4.5),
                Triple("onSurfaceVariant/surfaceVariant", c.onSurfaceVariant to c.surfaceVariant, 4.5),
                Triple("outline/background (borders)", c.outline to c.background, 3.0),
                Triple("onSurface/surfaceContainerHigh (dialog text)", c.onSurface to c.surfaceContainerHigh, 4.5),
                Triple("primary/surfaceContainerHigh (dialog buttons)", c.primary to c.surfaceContainerHigh, 4.5),
                Triple("outline/surfaceContainerHigh (dialog fields)", c.outline to c.surfaceContainerHigh, 3.0),
            ).forEach { (name, pair, min) ->
                val r = ratio(pair.first, pair.second)
                if (r < min) failures += "$theme $name = %.2f (needs $min)".format(r)
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** Dialogs, menus and sheets draw on the surfaceContainer slots; none may keep Material's default lavender. */
    @Test
    fun containerSlotsComeFromTheTheme() {
        val defaults = listOf(lightColorScheme(), darkColorScheme())
        val leftovers = ThemeId.entries.flatMap { theme ->
            val c = colorSchemeFor(theme)
            listOf(
                "surfaceContainerLowest" to c.surfaceContainerLowest, "surfaceContainerLow" to c.surfaceContainerLow,
                "surfaceContainer" to c.surfaceContainer, "surfaceContainerHigh" to c.surfaceContainerHigh,
                "surfaceContainerHighest" to c.surfaceContainerHighest,
            ).filter { (slot, color) -> defaults.any { d -> color == slotOf(d, slot) } }.map { "$theme ${it.first}" }
        }
        assertTrue(leftovers.joinToString("\n"), leftovers.isEmpty())
    }

    private fun slotOf(c: androidx.compose.material3.ColorScheme, slot: String) = when (slot) {
        "surfaceContainerLowest" -> c.surfaceContainerLowest
        "surfaceContainerLow" -> c.surfaceContainerLow
        "surfaceContainer" -> c.surfaceContainer
        "surfaceContainerHigh" -> c.surfaceContainerHigh
        else -> c.surfaceContainerHighest
    }
}
