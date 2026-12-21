package com.wheelsofsteel.jukebox.NowPlaying.View

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.NowPlaying.Model.NowPlayingState
import com.wheelsofsteel.jukebox.NowPlaying.View.components.AlbumArtView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.ProgressBarView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.UpNextView
import com.wheelsofsteel.jukebox.NowPlaying.ViewModel.NowPlayingViewModel
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.SongSource

/** The now playing section: wires [NowPlayingViewModel] state into the stateless [NowPlayingContent]. */
@Composable
fun NowPlayingView(viewModel: NowPlayingViewModel, modifier: Modifier = Modifier) {
    NowPlayingContent(viewModel.state.collectAsStateWithLifecycle().value, viewModel::dismissNotice, modifier)
}

/** Stateless layout: album art, title, artist, progress, the next songs, and the host notice if there is one. */
@Composable
fun NowPlayingContent(state: NowPlayingState, onDismissNotice: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.notice?.let { notice ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(notice, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = onDismissNotice, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dismiss)) }
            }
        }
        if (state.title == null) {
            Text(stringResource(R.string.nothing_playing), style = MaterialTheme.typography.titleLarge)
        } else {
            // YouTube songs get the official player here in a later change; until then every song shows its art tile.
            AlbumArtView(state.sourceId.takeIf { state.source == SongSource.LOCAL }.orEmpty(), state.title)
            Text(state.title, style = MaterialTheme.typography.headlineMedium)
            Text(state.artist, style = MaterialTheme.typography.titleMedium)
            ProgressBarView(state.progress, state.positionMs, state.durationMs)
        }
        UpNextView(state.upNext)
    }
}
