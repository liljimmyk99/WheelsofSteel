package com.wheelsofsteel.jukebox.HostSettings.View

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.HostSettings.ViewModel.HostSettingsViewModel
import com.wheelsofsteel.jukebox.R

/** The host's switches: wires [HostSettingsViewModel] state into the stateless [HostSettingsContent]. */
@Composable
fun HostSettingsView(viewModel: HostSettingsViewModel, modifier: Modifier = Modifier) {
    HostSettingsContent(
        viewModel.autoplayEnabled.collectAsStateWithLifecycle().value, viewModel::setAutoplay,
        viewModel.explicitFilterEnabled.collectAsStateWithLifecycle().value, viewModel::setExplicitFilter, modifier,
    )
}

/** Stateless layout: one labelled switch per setting. */
@Composable
fun HostSettingsContent(
    autoplay: Boolean,
    onAutoplay: (Boolean) -> Unit,
    explicitFilter: Boolean,
    onExplicitFilter: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
        SwitchRow(stringResource(R.string.settings_autoplay), stringResource(R.string.settings_autoplay_help), autoplay, onAutoplay)
        SwitchRow(stringResource(R.string.settings_explicit), stringResource(R.string.settings_explicit_help), explicitFilter, onExplicitFilter)
    }
}

/** A switch with a label and a line of help; the whole label area is part of the 48 dp row. */
@Composable
private fun SwitchRow(label: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Switch(checked = checked, onCheckedChange = onChange)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(help, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
