package com.wheelsofsteel.jukebox.Shared.Model

import java.security.SecureRandom
import java.util.Random

/** Creates the 4-character room codes guests type to join. */
object RoomCodeGenerator {
    /** Letters and digits without look-alikes (no 0/O, 1/I/L), so codes are easy to read aloud and type. */
    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val LENGTH = 4

    private val secureRandom = SecureRandom()

    /** Returns a new random code; [random] can be replaced in tests. */
    fun generate(random: Random = secureRandom): String =
        String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    /** Upper-cases and trims what a guest typed so "ab3k " matches "AB3K". */
    fun normalize(input: String): String = input.trim().uppercase()
}
