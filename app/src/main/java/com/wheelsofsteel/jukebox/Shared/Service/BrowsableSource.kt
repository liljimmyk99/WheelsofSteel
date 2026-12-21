package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.Song

/** A [MusicSource] whose whole catalogue can be paged through, so guests can browse as well as search. */
interface BrowsableSource : MusicSource {
    /** Up to [limit] songs starting at [offset], sorted by title. An empty list means the end. */
    suspend fun browse(offset: Int, limit: Int): List<Song>
}
