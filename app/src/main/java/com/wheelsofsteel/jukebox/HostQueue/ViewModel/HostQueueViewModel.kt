package com.wheelsofsteel.jukebox.HostQueue.ViewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wheelsofsteel.jukebox.HostQueue.Model.HostQueueItem
import com.wheelsofsteel.jukebox.HostQueue.Model.HostQueueState
import com.wheelsofsteel.jukebox.Shared.Model.OrderMode
import com.wheelsofsteel.jukebox.Shared.Model.Ordering
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Drives the host's queue list: shows the queue in play order and sends the host's mode and drag changes to [queueManager]. */
class HostQueueViewModel(private val queueManager: QueueManager) : ViewModel() {
    /** Observable screen state, like an `@Published` property. */
    val state: StateFlow<HostQueueState> = queueManager.state.map { queue ->
        HostQueueState(
            items = Ordering.order(queue).map { HostQueueItem(it.id, it.song.title, it.song.artist, it.addedBy, queue.score(it.id)) },
            mode = queue.mode,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HostQueueState())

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
}
