package com.wheelsofsteel.jukebox.Shared.Model

import kotlin.math.pow

/** What fills the player (now playing) background: the theme's own, a solid color, or the photo the host picked. */
sealed interface PlayerBackground {
    /** The theme's own background (the default, and what "Reset to theme" brings back). */
    data object Theme : PlayerBackground

    /** A solid color, as an ARGB int. */
    data class Solid(val argb: Int) : PlayerBackground

    /** The picked photo kept in the app's files; [version] changes with every new photo so the screen reloads it. */
    data class Image(val version: Long) : PlayerBackground

    /** Text form for saving on the tablet. */
    fun encode(): String = when (this) {
        Theme -> "theme"
        is Solid -> "color:$argb"
        is Image -> "image:$version"
    }

    companion object {
        /** Reads what [encode] wrote; anything unknown or broken gives [Theme]. */
        fun decode(text: String?): PlayerBackground = when {
            text == null -> Theme
            text.startsWith("color:") -> text.removePrefix("color:").toIntOrNull()?.let(::Solid) ?: Theme
            text.startsWith("image:") -> text.removePrefix("image:").toLongOrNull()?.let(::Image) ?: Theme
            else -> Theme
        }
    }
}

/** WCAG contrast maths used to keep text readable on a custom background (spec: at least 4.5:1). */
object Contrast {
    const val WHITE = 0xFFFFFFFF.toInt()
    const val BLACK = 0xFF000000.toInt()

    /** Relative luminance of an ARGB color, 0 (black) to 1 (white). */
    fun luminance(argb: Int): Double {
        fun channel(shift: Int): Double {
            val s = ((argb shr shift) and 0xFF) / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** Contrast ratio between two colors, 1 to 21. */
    fun ratio(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /** White or black, whichever reads better on [background]; never worse than about 4.58:1. */
    fun textOn(background: Int): Int = if (ratio(WHITE, background) >= ratio(BLACK, background)) WHITE else BLACK

    /** The brightest a photo can get once the dimming layer of [dimAlpha] is on it: a white pixel under a black layer. */
    fun brightestUnderDim(dimAlpha: Float): Int {
        val v = Math.round(255 * (1 - dimAlpha))
        return 0xFF000000.toInt() or (v shl 16) or (v shl 8) or v
    }
}
