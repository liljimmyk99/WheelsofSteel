package com.wheelsofsteel.jukebox.Shared.Model

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/** Encodes text as a QR module grid (true = dark) that a View can draw. */
object QrMatrix {
    /** Returns the grid without a quiet zone; the View adds its own margin. */
    fun encode(text: String): List<List<Boolean>> {
        val bits = QRCodeWriter().encode(
            text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0),
        )
        return List(bits.height) { y -> List(bits.width) { x -> bits[x, y] } }
    }
}
