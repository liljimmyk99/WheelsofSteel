package com.wheelsofsteel.jukebox.HostGuests.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.HostGuests.Model.HostGuestItem
import com.wheelsofsteel.jukebox.R

/** One guest: name (with a "muted" note) and the host's Mute/Unmute and Kick buttons. */
@Composable
fun GuestRowView(guest: HostGuestItem, onMute: () -> Unit, onKick: () -> Unit, modifier: Modifier = Modifier) {
    val muteLabel = stringResource(if (guest.muted) R.string.guest_unmute_description else R.string.guest_mute_description, guest.name)
    val kickLabel = stringResource(R.string.guest_kick_description, guest.name)
    Row(modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(guest.name, style = MaterialTheme.typography.titleMedium)
            if (guest.muted) {
                Text(stringResource(R.string.guest_muted), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f))
            }
        }
        TextButton(onClick = onMute, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = muteLabel }) {
            Text(stringResource(if (guest.muted) R.string.guest_unmute else R.string.guest_mute))
        }
        TextButton(onClick = onKick, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = kickLabel }) {
            Text(stringResource(R.string.guest_kick))
        }
    }
}
