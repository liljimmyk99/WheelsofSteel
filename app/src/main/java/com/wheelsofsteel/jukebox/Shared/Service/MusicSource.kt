package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.Song

/** A place songs can be searched and added from (host tablet files, YouTube). */
interface MusicSource {
    /** Songs matching [query], best first. May throw (offline, quota); [MusicSourceRegistry] contains that. */
    suspend fun search(query: String): List<Song>
}
