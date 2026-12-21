package com.wheelsofsteel.jukebox.Shared.Service

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/**
 * Keeps the host's chosen player photo in the app's private files. The photo picker only lends access to a photo for a while,
 * so [import] copies it; that is also why no storage permission is needed.
 */
class BackgroundImageStore(private val context: Context) {
    private val file get() = File(context.filesDir, "player_background")

    /** Copies the photo at [uri] into the app; false if it cannot be read (the old photo stays). */
    fun import(uri: Uri): Boolean = runCatching {
        val temp = File(context.filesDir, "player_background.tmp")
        context.contentResolver.openInputStream(uri)!!.use { input -> temp.outputStream().use { input.copyTo(it) } }
        temp.renameTo(file)
    }.getOrDefault(false)

    /** The saved photo, shrunk to at most [MAX_SIDE] pixels on its long side, or null if there is none or it is broken. */
    fun load(): ImageBitmap? = runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(info.size.width, info.size.height))
            decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
        }.asImageBitmap()
    }.getOrNull()

    private companion object { const val MAX_SIDE = 1920 }
}
