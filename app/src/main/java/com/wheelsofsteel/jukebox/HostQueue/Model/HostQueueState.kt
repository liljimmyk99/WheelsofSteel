package com.wheelsofsteel.jukebox.HostQueue.Model

import com.wheelsofsteel.jukebox.Shared.Model.OrderMode
import com.wheelsofsteel.jukebox.Shared.Model.Song

/** One row on the host's queue list. [score] is the net votes. */
data class HostQueueItem(val id: String, val title: String, val artist: String, val addedBy: String, val score: Int)

/** What the host queue section shows: rows in play order and the current order mode. */
data class HostQueueState(val items: List<HostQueueItem> = emptyList(), val mode: OrderMode = OrderMode.FIRST_COME)

/**
 * The host's "Add a song" dialog: library [results] for the last search, [message] (a string resource id)
 * saying how the last add or lookup went, and [busy] while a search or YouTube lookup runs.
 */
data class HostAddSongState(val results: List<Song> = emptyList(), val message: Int? = null, val busy: Boolean = false)
