package com.wheelsofsteel.jukebox.HostHome.View.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.wheelsofsteel.jukebox.R

/** The address guests can type if they cannot scan the QR code. */
@Composable
fun JoinAddressView(address: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.join_address_label), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        SelectionContainer {
            Text(
                address,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium),
            )
        }
    }
}
