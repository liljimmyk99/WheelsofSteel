package com.wheelsofsteel.jukebox.HostQueue.View.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** A chevron pointing up or down, drawn as a 1.5 dp line (18 dp box) in [color]. Decorative: the button around it carries the label. */
@Composable
fun ChevronIcon(up: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val w = size.width
        val tip = if (up) w * 0.34f else w * 0.66f
        val ends = if (up) w * 0.62f else w * 0.38f
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.22f, ends), Offset(w * 0.5f, tip), stroke.width, stroke.cap)
        drawLine(color, Offset(w * 0.5f, tip), Offset(w * 0.78f, ends), stroke.width, stroke.cap)
    }
}

/** Three short lines, the usual "drag to reorder" handle, in the same 18 dp box and stroke as [ChevronIcon]. */
@Composable
fun GripIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val w = size.width
        listOf(0.3f, 0.5f, 0.7f).forEach { y ->
            drawLine(color, Offset(w * 0.2f, w * y), Offset(w * 0.8f, w * y), 1.5.dp.toPx(), StrokeCap.Round)
        }
    }
}
