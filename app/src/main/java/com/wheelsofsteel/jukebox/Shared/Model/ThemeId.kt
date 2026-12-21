package com.wheelsofsteel.jukebox.Shared.Model

/**
 * The six jukebox themes. [wireId] is the name sent to guest phones (it is also the `data-theme` value in the guest CSS),
 * so never rename it without changing `assets/guest/theme.js` and `app.css`.
 */
enum class ThemeId(val wireId: String) {
    MODERN("modern"),
    RETRO("retro"),
    NEON("neon"),
    VINYL("vinyl"),
    CASSETTE("cassette"),
    TIKI("tiki");

    companion object {
        /** The theme every session starts with. */
        val DEFAULT = MODERN

        /** The theme named [wireId], or [DEFAULT] when it is unknown. */
        fun fromWireId(wireId: String?): ThemeId = entries.firstOrNull { it.wireId == wireId } ?: DEFAULT
    }
}
