package com.wheelsofsteel.jukebox.HostSettings.View.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId

/** The six themes as selectable chips (48 dp tall); the chosen one is announced as selected by TalkBack. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePickerView(selected: ThemeId, onSelect: (ThemeId) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.settings_theme_help), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeId.entries.forEach { theme ->
                FilterChip(
                    selected = theme == selected,
                    onClick = { onSelect(theme) },
                    label = { Text(stringResource(themeName(theme))) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

/** The display name of [theme]. */
private fun themeName(theme: ThemeId) = when (theme) {
    ThemeId.MODERN -> R.string.theme_modern
    ThemeId.RETRO -> R.string.theme_retro
    ThemeId.NEON -> R.string.theme_neon
    ThemeId.VINYL -> R.string.theme_vinyl
    ThemeId.CASSETTE -> R.string.theme_cassette
    ThemeId.TIKI -> R.string.theme_tiki
}
