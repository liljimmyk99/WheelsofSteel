package com.wheelsofsteel.jukebox.HostGuests.View.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wheelsofsteel.jukebox.R

/** "Remove [name]?" confirmation: kicking deletes the guest's songs and blocks their device, so it is never one tap. */
@Composable
fun KickConfirmDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.kick_confirm_title, name)) },
        text = { Text(stringResource(R.string.kick_confirm_body)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.guest_kick)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
