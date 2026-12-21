package com.wheelsofsteel.jukebox.HostHome.View.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R

/** Shown while hosting with no network: explains that guests need Wi-Fi and offers the hotspot settings. */
@Composable
fun NetworkGuidanceCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    OutlinedCard(modifier, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.no_network_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.no_network_body), style = MaterialTheme.typography.bodyLarge)
            Button(onClick = { openHotspotSettings(context) }, Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.open_hotspot_settings))
            }
        }
    }
}

/**
 * Opens the system hotspot screen. Apps cannot switch the hotspot on themselves, so this only guides
 * the host there; if the tethering screen is missing on this device it falls back to wireless settings.
 */
private fun openHotspotSettings(context: Context) {
    val tether = Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings")
    try {
        context.startActivity(tether)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    } catch (_: SecurityException) {
        context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }
}
