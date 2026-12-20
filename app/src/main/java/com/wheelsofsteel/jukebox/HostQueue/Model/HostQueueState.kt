package com.wheelsofsteel.jukebox.HostQueue.Model

import com.wheelsofsteel.jukebox.Shared.Model.OrderMode

/** One row on the host's queue list. [score] is the net votes. */
data class HostQueueItem(val id: String, val title: String, val artist: String, val addedBy: String, val score: Int)

/** What the host queue section shows: rows in play order and the current order mode. */
data class HostQueueState(val items: List<HostQueueItem> = emptyList(), val mode: OrderMode = OrderMode.FIRST_COME)
