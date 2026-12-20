package com.wheelsofsteel.jukebox.HostHome.View.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.Shared.Model.QrMatrix

/** Draws [content] as a black-on-white QR code with a quiet zone, described to TalkBack by [description]. */
@Composable
fun QrCodeView(content: String, description: String, modifier: Modifier = Modifier) {
    val modules = remember(content) { QrMatrix.encode(content) }
    Canvas(
        modifier
            .size(240.dp)
            .aspectRatio(1f)
            .background(Color.White)
            .padding(16.dp)
            .semantics { contentDescription = description },
    ) {
        val cell = size.width / modules.size
        modules.forEachIndexed { y, row ->
            row.forEachIndexed { x, dark ->
                if (dark) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}
