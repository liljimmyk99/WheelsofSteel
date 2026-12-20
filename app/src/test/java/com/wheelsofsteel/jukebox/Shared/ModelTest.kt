package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.JoinUrl
import com.wheelsofsteel.jukebox.Shared.Model.QrMatrix
import com.wheelsofsteel.jukebox.Shared.Model.RoomCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    @Test fun roomCodesAreFourCharsFromAlphabet() {
        repeat(500) {
            val code = RoomCodeGenerator.generate()
            assertEquals(4, code.length)
            assertTrue(code.all { it in RoomCodeGenerator.ALPHABET })
        }
    }

    @Test fun alphabetHasNoLookAlikes() {
        assertTrue("0O1IL".none { it in RoomCodeGenerator.ALPHABET })
    }

    @Test fun normalizeTrimsAndUppercases() = assertEquals("AB3K", RoomCodeGenerator.normalize(" ab3k "))

    @Test fun joinUrlContainsIpPortAndCode() =
        assertEquals("http://192.168.1.20:8080/?code=AB3K", JoinUrl.build("192.168.1.20", "AB3K"))

    @Test fun joinAddressIsIpAndPort() = assertEquals("192.168.1.20:8080", JoinUrl.address("192.168.1.20"))

    @Test fun qrMatrixIsSquareAndNonEmpty() {
        val m = QrMatrix.encode("http://192.168.1.20:8080/?code=AB3K")
        assertTrue(m.size >= 21)
        assertTrue(m.all { it.size == m.size })
        assertTrue(m.flatten().any { it })
    }
}
