package com.wheelsofsteel.jukebox.NowPlaying.View.components

import android.content.ContentUris
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Album art of a local song, read from MediaStore; a plain tile with the title's first letter when there is none. */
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
    val size = modifier.size(280.dp)
    val image = art
    if (image != null) {
        Image(image, stringResource(R.string.album_art, title), size, contentScale = ContentScale.Crop)
    } else {
        Box(size.background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            Text(title.take(1).uppercase(), style = MaterialTheme.typography.displayLarge)
        }
    }
}
