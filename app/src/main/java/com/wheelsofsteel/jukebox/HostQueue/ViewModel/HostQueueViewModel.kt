package com.wheelsofsteel.jukebox.HostQueue.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.HostQueue.Model.HostAddSongState
import com.wheelsofsteel.jukebox.HostQueue.Model.HostQueueItem
import com.wheelsofsteel.jukebox.HostQueue.Model.HostQueueState
import com.wheelsofsteel.jukebox.R
import com.wheelsofsteel.jukebox.Shared.Model.AddResult
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.OrderMode
import com.wheelsofsteel.jukebox.Shared.Model.Ordering
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Service.MusicSourceRegistry
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.YouTubeLinkResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives the host's queue list: shows the queue in play order and sends the host's mode and drag changes to [queueManager].
 * Also drives the host's "Add a song" dialog: searches the tablet library ([musicSources]) and looks up pasted
 * YouTube links ([youTube], null when the build has no API key), then adds as the host.
 */
class HostQueueViewModel(
    private val queueManager: QueueManager,
    private val musicSources: MusicSourceRegistry = MusicSourceRegistry(),
    private val youTube: YouTubeLinkResolver? = null,
) : ViewModel() {
    /** Observable screen state, like an `@Published` property. */
    val state: StateFlow<HostQueueState> = queueManager.state.map { queue ->
        HostQueueState(
            items = Ordering.order(queue).map { HostQueueItem(it.id, it.song.title, it.song.artist, it.addedBy, queue.score(it.id)) },
            mode = queue.mode,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HostQueueState())

    private val mutableAddSong = MutableStateFlow(HostAddSongState())

    /** The "Add a song" dialog's state, like an `@Published` property. */
    val addSong: StateFlow<HostAddSongState> = mutableAddSong

    /** Switch between first-come order and by-votes order. */
    fun setByVotes(byVotes: Boolean) =
        queueManager.setMode(if (byVotes) OrderMode.BY_VOTES else OrderMode.FIRST_COME)

    /** Host removes the row [id] from the queue. */
    fun remove(id: String) {
        queueManager.remove(id)
    }

    /** Host puts the row [id] first in line. */
    fun pinToNext(id: String) {
        queueManager.pinToNext(id)
    }

    /** Host drag, or the up/down buttons: put the row [id] at position [toIndex]. */
    fun move(id: String, toIndex: Int) {
        queueManager.move(id, toIndex)
    }

    /** Searches the tablet library for [query]; explicit songs are hidden when the filter is on, as for guests. */
    fun search(query: String) {
        if (query.isBlank()) return mutableAddSong.update { it.copy(results = emptyList(), message = null) }
        mutableAddSong.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val result = musicSources.search(query)
            val songs = result.songs.filterNot(queueManager::blocks)
            val message = when {
                result.failed -> R.string.host_add_search_failed
                songs.isEmpty() -> R.string.host_add_no_results
                else -> null
            }
            mutableAddSong.update { HostAddSongState(songs, message) }
        }
    }

    /** Looks up a pasted YouTube [url] and adds it. Same checks as the guest `/api/link` route. */
    fun addLink(url: String) {
        val videoId = YouTubeLinkResolver.videoId(url) ?: return showMessage(R.string.host_add_invalid_link)
        val resolver = youTube ?: return showMessage(R.string.host_add_youtube_unavailable)
        mutableAddSong.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val song = try {
                resolver.resolve(videoId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@launch showMessage(R.string.host_add_youtube_unreachable)
            }
            if (song == null) showMessage(R.string.host_add_unavailable_video) else add(song)
        }
    }

    /** Adds [song] as the host: the queue lock and the fair-play limit do not apply (see [QueueManager.add]). */
    fun add(song: Song) {
        val message = when (queueManager.add(song, guestToken = "", guestName = JukeboxConfig.HOST_NAME, byHost = true)) {
            is AddResult.Added -> R.string.host_add_added
            AddResult.Duplicate -> R.string.host_add_duplicate
            AddResult.Explicit -> R.string.host_add_explicit
            AddResult.QueueFull -> R.string.host_add_queue_full
            // Locked and LimitReached never happen for the host; Invalid means the song data was unusable.
            AddResult.Invalid, AddResult.Locked, AddResult.LimitReached -> R.string.host_add_invalid
        }
        showMessage(message)
    }

    /** Clears results and message when the dialog closes, so it opens fresh next time. */
    fun resetAddSong() {
        mutableAddSong.value = HostAddSongState()
    }

    // Ends any busy state and shows one result line in the dialog.
    private fun showMessage(message: Int) = mutableAddSong.update { it.copy(message = message, busy = false) }
}
