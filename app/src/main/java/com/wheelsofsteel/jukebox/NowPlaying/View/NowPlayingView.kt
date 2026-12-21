package com.wheelsofsteel.jukebox.NowPlaying.View

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wheelsofsteel.jukebox.NowPlaying.Model.NowPlayingState
import com.wheelsofsteel.jukebox.NowPlaying.View.components.AlbumArtView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.PlaybackControlsView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.PlayerBackgroundView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.ProgressBarView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.UpNextView
import com.wheelsofsteel.jukebox.NowPlaying.View.components.YouTubePlayerView
import com.wheelsofsteel.jukebox.NowPlaying.ViewModel.NowPlayingViewModel
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.Shared.Model.SongSource

/** The now playing section: wires [NowPlayingViewModel] state into the stateless [NowPlayingContent]. */
@Composable
fun NowPlayingView(viewModel: NowPlayingViewModel, modifier: Modifier = Modifier) {
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.appStopped() }
    val background = viewModel.background.collectAsStateWithLifecycle().value
    val image = if (background is PlayerBackground.Image) remember(background) { viewModel.backgroundImage() } else null
    PlayerBackgroundView(background, image, modifier) {
        NowPlayingContent(
            viewModel.state.collectAsStateWithLifecycle().value, viewModel::dismissNotice,
            viewModel::youTubeState, viewModel::youTubeEnded, viewModel::youTubeFailed, viewModel::togglePlay, viewModel::skip,
        )
    }
}

/**
 * Stateless layout: album art, title, artist, progress, pause and skip, the next songs, and the host notice if there is one.
 * Given a bounded height (the tablet's left column) it pins pause and skip at the bottom and scrolls everything else above them;
 * in the stacked phone layout the height is unbounded and everything flows in one column.
 */
@Composable
fun NowPlayingContent(
    state: NowPlayingState,
    onDismissNotice: () -> Unit,
    onYouTubeState: (entryId: String, playing: Boolean, positionMs: Long) -> Unit,
    onYouTubeEnded: (entryId: String) -> Unit,
    onYouTubeFailed: (entryId: String, notice: String) -> Unit,
    onTogglePlay: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val pinned = constraints.hasBoundedHeight
        Column(
            Modifier.fillMaxWidth().then(if (pinned) Modifier.fillMaxHeight() else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                if (pinned) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, if (pinned) Alignment.CenterVertically else Alignment.Top),
            ) {
                state.notice?.let { notice ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(notice, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TextButton(onClick = onDismissNotice, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dismiss)) }
                    }
                }
                if (state.title == null) {
                    Text(stringResource(R.string.nothing_playing), style = MaterialTheme.typography.titleLarge)
                } else {
                    // YouTube songs play in the official player; nothing is drawn over it, the title and progress sit below.
                    if (state.source == SongSource.YOUTUBE) {
                        key(state.entryId) { YouTubePlayerView(
                            state.sourceId, state.isPlaying,
                            // Each report names its song, so a late one from a closing player is ignored (issue #76).
                            { playing, positionMs -> onYouTubeState(state.entryId, playing, positionMs) },
                            { onYouTubeEnded(state.entryId) },
                            { onYouTubeFailed(state.entryId, it) },
                        ) }
                    } else {
                        AlbumArtView(state.sourceId, state.title)
                    }
                    Text(state.title, style = MaterialTheme.typography.headlineMedium)
                    Text(state.artist, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f))
                    ProgressBarView(state.progress, state.positionMs, state.durationMs)
                    if (!pinned) PlaybackControlsView(state.title, state.isPlaying, onTogglePlay, onSkip)
                }
                if (pinned) UpNextView(state.upNext)
            }
            if (pinned && state.title != null) PlaybackControlsView(state.title, state.isPlaying, onTogglePlay, onSkip)
            if (!pinned) UpNextView(state.upNext)
        }
    }
}
