package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.ExplicitFilter
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Songs stored on the host tablet. Guests can search and browse them; they play through `PlaybackService`. */
class LocalMusicSource(private val reader: LibraryReader) : BrowsableSource {
    override suspend fun search(query: String): List<Song> =
        withContext(Dispatchers.IO) { reader.query(query, 0, JukeboxConfig.SEARCH_LIMIT).map(::tidy) }

    override suspend fun browse(offset: Int, limit: Int): List<Song> =
        withContext(Dispatchers.IO) { reader.query(null, offset.coerceAtLeast(0), limit.coerceIn(1, JukeboxConfig.LIBRARY_PAGE_SIZE)).map(::tidy) }

    /** MediaStore reports missing tags as `<unknown>` or blank; show something readable instead. */
    private fun tidy(song: Song) = song.copy(
        title = song.title.ifBlank { "Untitled" },
        artist = song.artist.takeUnless { it.isBlank() || it == "<unknown>" } ?: "Unknown artist",
        explicit = ExplicitFilter.titleLooksExplicit(song.title),
    )

    companion object {
        /** SQL LIKE pattern matching [text] anywhere; `%`, `_` and `\` the guest typed are escaped so they match literally. */
        fun likePattern(text: String): String =
            "%" + text.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
    }
}
