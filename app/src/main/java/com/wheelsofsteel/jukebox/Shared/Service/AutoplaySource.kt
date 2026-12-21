package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.Song
import kotlin.random.Random

/** Where songs come from when the queue is empty and the host has autoplay on. */
interface AutoplaySource {
    /** A song to play now, or null if there is nothing to play. */
    suspend fun next(): Song?
}

/**
 * Shuffles the tablet's own library: it reads the songs once into a pool (at most
 * [JukeboxConfig.AUTOPLAY_POOL_MAX]), plays them in random order and reshuffles when the pool is used up,
 * so a song does not repeat until the rest have played. Local files only, so it works offline.
 */
class ShuffleLibraryAutoplay(
    private val library: BrowsableSource,
    private val random: Random = Random.Default,
    /** Songs this returns false for are never picked (the explicit filter). */
    private val allowed: (Song) -> Boolean = { true },
) : AutoplaySource {
    private val pool = ArrayDeque<Song>()
    private var lastPlayed: Song? = null

    override suspend fun next(): Song? {
        if (pool.isEmpty()) refill()
        // Checked again here: the host may have turned the filter on after the pool was filled.
        while (true) {
            val song = pool.removeFirstOrNull() ?: return null
            if (!allowed(song)) continue
            lastPlayed = song
            return song
        }
    }

    /** Reads the library in pages and shuffles it; the song that just played goes last so it is not repeated back to back. */
    private suspend fun refill() {
        val songs = mutableListOf<Song>()
        while (songs.size < JukeboxConfig.AUTOPLAY_POOL_MAX) {
            val page = library.browse(songs.size, JukeboxConfig.LIBRARY_PAGE_SIZE)
            if (page.isEmpty()) break
            songs += page
        }
        val shuffled = songs.filter(allowed).shuffled(random) // pre-filtered so an all-blocked library ends up empty
        val last = lastPlayed
        pool.addAll(if (last != null && shuffled.size > 1 && shuffled.first().id == last.id) shuffled.drop(1) + shuffled.first() else shuffled)
    }
}
