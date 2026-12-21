package com.wheelsofsteel.jukebox.NowPlaying.View.components

import android.content.ContentUris
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Album art of a local song, read from MediaStore; a record-label placeholder when there is none. */
@Composable
fun AlbumArtView(songId: String, title: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val art by produceState<ImageBitmap?>(null, songId) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId.toLong())
                context.contentResolver.loadThumbnail(uri, Size(512, 512), null).asImageBitmap()
            }.getOrNull()
        }
    }
    // At most 420 dp, and never more than 45% of the screen height, so the title and progress stay in view.
    val maxSize = minOf(420, (LocalConfiguration.current.screenHeightDp * 0.45f).toInt()).dp
    val size = modifier.widthIn(max = maxSize).fillMaxWidth().aspectRatio(1f)
    val image = art
    if (image != null) {
        Image(image, stringResource(R.string.album_art, title), size, contentScale = ContentScale.Crop)
    } else {
        VinylPlaceholderView(size)
    }
}
