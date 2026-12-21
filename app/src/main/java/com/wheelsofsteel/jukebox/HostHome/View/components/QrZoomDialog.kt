package com.wheelsofsteel.jukebox.HostHome.View.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wheelsofsteel.jukebox.R

/** Full-screen QR code so guests across the room can scan it; a tap anywhere or Back closes it. */
@Composable
fun QrZoomDialog(content: String, description: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(onClickLabel = stringResource(R.string.qr_close), onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            QrCodeView(content, description, Modifier.fillMaxHeight(0.85f).aspectRatio(1f))
        }
    }
}
