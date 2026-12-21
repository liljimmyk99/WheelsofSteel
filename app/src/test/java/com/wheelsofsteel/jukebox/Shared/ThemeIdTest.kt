package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeIdTest {
    @Test fun sixThemesWithUniqueWireIds() {
        assertEquals(6, ThemeId.entries.size)
        assertEquals(6, ThemeId.entries.map { it.wireId }.toSet().size)
    }

    @Test fun unknownWireIdFallsBackToModern() {
        assertEquals(ThemeId.NEON, ThemeId.fromWireId("neon"))
        assertEquals(ThemeId.MODERN, ThemeId.fromWireId("nope"))
        assertEquals(ThemeId.MODERN, ThemeId.fromWireId(null))
    }
}
