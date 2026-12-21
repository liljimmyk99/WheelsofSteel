package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.LibraryReader
import com.wheelsofsteel.jukebox.Shared.Service.LocalMusicSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMusicSourceTest {
    private class FakeReader(val songs: List<Song>) : LibraryReader {
        var lastLimit = 0
        var lastSearch: String? = "unset"
        override fun query(search: String?, offset: Int, limit: Int): List<Song> {
            lastLimit = limit; lastSearch = search
            return songs.drop(offset).take(limit)
        }
    }
    private fun song(id: Int, title: String = "T$id", artist: String = "A") = Song(SongSource.LOCAL, "$id", title, artist, 1000)

    @Test fun likePatternEscapesWildcardsSoTheyMatchLiterally() {
        assertEquals("%100\\% \\_ \\\\%", LocalMusicSource.likePattern(" 100% _ \\ "))
    }

    @Test fun missingTagsGetReadableNames() = runBlocking {
        val source = LocalMusicSource(FakeReader(listOf(song(1, title = " ", artist = "<unknown>"))))
        val result = source.search("x").single()
        assertEquals("Untitled", result.title)
        assertEquals("Unknown artist", result.artist)
    }

    @Test fun searchPassesTheQueryAndBrowsePagesWithAClampedSize() = runBlocking {
        val reader = FakeReader((1..120).map { song(it) })
        val source = LocalMusicSource(reader)
        source.search("abc")
        assertEquals("abc", reader.lastSearch)
        assertEquals(JukeboxConfig.SEARCH_LIMIT, reader.lastLimit)
        assertEquals(50, source.browse(0, 5000).size)
        assertEquals(null, reader.lastSearch)
        assertEquals("T51", source.browse(50, 50).first().title)
        assertEquals(20, source.browse(100, 50).size)
        assertEquals("T1", source.browse(-5, 50).first().title)
    }
}
