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
import com.wheelsofsteel.jukebox.HostSettings.View.components.StepperRowView
import android.net.Uri
import com.wheelsofsteel.jukebox.HostSettings.View.components.BackgroundPickerView
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.HostSettings.View.components.SwitchRowView
import com.wheelsofsteel.jukebox.HostSettings.View.components.ThemePickerView
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import com.wheelsofsteel.jukebox.HostSettings.ViewModel.HostSettingsViewModel
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig

/** The host's switches: wires [HostSettingsViewModel] state into the stateless [HostSettingsContent]. */
@Composable
fun HostSettingsView(viewModel: HostSettingsViewModel, modifier: Modifier = Modifier) {
    HostSettingsContent(
        viewModel.theme.collectAsStateWithLifecycle().value, viewModel::setTheme,
        viewModel.playerBackground.collectAsStateWithLifecycle().value, viewModel::setBackgroundColor, viewModel::setBackgroundPhoto, viewModel::resetBackground,
        viewModel.autoplayEnabled.collectAsStateWithLifecycle().value, viewModel::setAutoplay,
        viewModel.explicitFilterEnabled.collectAsStateWithLifecycle().value, viewModel::setExplicitFilter,
        viewModel.queueLocked.collectAsStateWithLifecycle().value, viewModel::setQueueLocked,
        viewModel.roomLocked.collectAsStateWithLifecycle().value, viewModel::setRoomLocked,
        viewModel.fairPlayEnabled.collectAsStateWithLifecycle().value, viewModel::setFairPlay,
        viewModel.maxSongsPerGuest.collectAsStateWithLifecycle().value, viewModel::changeMaxSongs,
        viewModel.skipVoteEnabled.collectAsStateWithLifecycle().value, viewModel::setSkipVote,
        viewModel.skipVotePercent.collectAsStateWithLifecycle().value, viewModel::changeSkipPercent, modifier,
    )
}

/** Stateless layout: one labelled switch per setting. */
@Composable
fun HostSettingsContent(
    theme: ThemeId,
    onTheme: (ThemeId) -> Unit,
    background: PlayerBackground,
    onBackgroundColor: (Int) -> Unit,
    onBackgroundPhoto: (Uri) -> Unit,
    onBackgroundReset: () -> Unit,
    autoplay: Boolean,
    onAutoplay: (Boolean) -> Unit,
    explicitFilter: Boolean,
    onExplicitFilter: (Boolean) -> Unit,
    queueLocked: Boolean,
    onQueueLocked: (Boolean) -> Unit,
    roomLocked: Boolean,
    onRoomLocked: (Boolean) -> Unit,
    fairPlay: Boolean,
    onFairPlay: (Boolean) -> Unit,
    maxSongs: Int,
    onMaxSongs: (Int) -> Unit,
    skipVote: Boolean,
    onSkipVote: (Boolean) -> Unit,
    skipPercent: Int,
    onSkipPercent: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
        ThemePickerView(theme, onTheme)
        BackgroundPickerView(background, onBackgroundColor, onBackgroundPhoto, onBackgroundReset)
        SwitchRowView(stringResource(R.string.settings_autoplay), stringResource(R.string.settings_autoplay_help), autoplay, onAutoplay)
        SwitchRowView(stringResource(R.string.settings_explicit), stringResource(R.string.settings_explicit_help), explicitFilter, onExplicitFilter)
        SwitchRowView(stringResource(R.string.settings_lock), stringResource(R.string.settings_lock_help), queueLocked, onQueueLocked)
        SwitchRowView(stringResource(R.string.settings_room_lock), stringResource(R.string.settings_room_lock_help), roomLocked, onRoomLocked)
        SwitchRowView(stringResource(R.string.settings_fair_play), stringResource(R.string.settings_fair_play_help), fairPlay, onFairPlay)
        if (fairPlay) {
            StepperRowView(
                stringResource(R.string.settings_max_songs, maxSongs), stringResource(R.string.settings_max_songs_less), stringResource(R.string.settings_max_songs_more),
                maxSongs > JukeboxConfig.FAIR_PLAY_MIN_LIMIT, maxSongs < JukeboxConfig.FAIR_PLAY_MAX_LIMIT, onMaxSongs,
            )
        }
        SwitchRowView(stringResource(R.string.settings_skip_vote), stringResource(R.string.settings_skip_vote_help), skipVote, onSkipVote)
        if (skipVote) {
            StepperRowView(
                stringResource(R.string.settings_skip_percent, skipPercent), stringResource(R.string.settings_skip_percent_less), stringResource(R.string.settings_skip_percent_more),
                skipPercent > JukeboxConfig.SKIP_VOTE_MIN_PERCENT, skipPercent < JukeboxConfig.SKIP_VOTE_MAX_PERCENT, onSkipPercent,
            )
        }
    }
}
