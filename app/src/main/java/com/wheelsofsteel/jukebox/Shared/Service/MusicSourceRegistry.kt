package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.Song
import kotlinx.coroutines.CancellationException

/** Result of a search across sources: the merged [songs], and whether any source [failed] (so the UI can say so). */
data class SearchResult(val songs: List<Song>, val failed: Boolean)

/**
 * Fans a search out to every source so one queue can hold songs from both. A source that throws
 * (YouTube offline or out of quota) is skipped and flagged, so local results still come back.
 */
class MusicSourceRegistry(private val sources: List<MusicSource> = emptyList()) {
    /** Searches all [sources] in order and concatenates their results. A blank [query] returns nothing. */
    suspend fun search(query: String): SearchResult {
        if (query.isBlank()) return SearchResult(emptyList(), failed = false)
        var failed = false
        val songs = sources.flatMap { source ->
            try {
                source.search(query.trim())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed = true
                emptyList()
            }
        }
        return SearchResult(songs.distinctBy { it.id }, failed)
    }
}
