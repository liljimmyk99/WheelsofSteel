package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.Contrast
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerBackgroundTest {
    @Test fun encodeAndDecodeRoundTrip() {
        listOf(PlayerBackground.Theme, PlayerBackground.Solid(0xFF336699.toInt()), PlayerBackground.Solid(-1), PlayerBackground.Image(42L)).forEach {
            assertEquals(it, PlayerBackground.decode(it.encode()))
        }
    }

    @Test fun brokenOrMissingTextGivesTheme() {
        listOf(null, "", "color:zz", "image:", "other").forEach { assertEquals(PlayerBackground.Theme, PlayerBackground.decode(it)) }
    }

    @Test fun textOnAnyColorReaches4point5() {
        // Sweep the RGB cube coarsely, including the mid grays where white and black are closest.
        for (r in 0..255 step 17) for (g in 0..255 step 17) for (b in 0..255 step 17) {
            val bg = 0xFF000000.toInt() or (r shl 16) or (g shl 8) or b
            assertTrue("bg=$bg", Contrast.ratio(Contrast.textOn(bg), bg) >= 4.5)
        }
    }

    @Test fun dimmedPhotoKeepsWhiteTextAt4point5EvenOnWhitePixels() {
        val brightest = Contrast.brightestUnderDim(JukeboxConfig.IMAGE_DIM_ALPHA)
        assertTrue(Contrast.ratio(Contrast.WHITE, brightest) >= 4.5)
    }

    @Test fun settingTheBackgroundIsSavedThroughTheCallback() {
        val saved = mutableListOf<PlayerBackground>()
        val settings = HostSettings(PlayerBackground.Solid(1)) { saved += it }
        assertEquals(PlayerBackground.Solid(1), settings.playerBackground.value)
        settings.setPlayerBackground(PlayerBackground.Theme)
        assertEquals(PlayerBackground.Theme, settings.playerBackground.value)
        assertEquals(listOf<PlayerBackground>(PlayerBackground.Theme), saved)
    }
}
