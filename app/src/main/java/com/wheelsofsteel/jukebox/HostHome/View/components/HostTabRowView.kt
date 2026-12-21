package com.wheelsofsteel.jukebox.HostHome.View.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.compose.ui.res.stringResource
import com.wheelsofsteel.jukebox.R

/** Tabs of the host screen's right column, in display order. */
enum class HostTab(val labelRes: Int) {
    Join(R.string.tab_join),
    Queue(R.string.queue_title),
    Guests(R.string.guests_title),
    Settings(R.string.settings_title),
}

/**
 * Stateless tab row for the right column: the caller owns [selected] and gets taps through [onSelect].
 * Material tabs are 48 dp tall and announce themselves as tabs to TalkBack; colors follow the active theme.
 */
@Composable
fun HostTabRowView(selected: HostTab, onSelect: (HostTab) -> Unit, modifier: Modifier = Modifier) {
    // Silent tab switches: the system click sound would play over the music on the party speaker.
    SoundEffectOnInteraction(enabled = false) { TabRow(selected, onSelect, modifier) }
}

/** The tab row itself; [HostTabRowView] wraps it to turn off click sounds. */
@Composable
private fun TabRow(selected: HostTab, onSelect: (HostTab) -> Unit, modifier: Modifier) {
    PrimaryTabRow(
        selectedTabIndex = selected.ordinal,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        HostTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                // Muted unselected labels, so the selected tab reads by color and not only by the thin indicator.
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.titleSmall) },
            )
        }
    }
}
