package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.MusicSource
import com.wheelsofsteel.jukebox.Shared.Service.MusicSourceRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicSourceRegistryTest {
    private fun song(source: SongSource, id: String) = Song(source, id, "T$id", "A", 1000)
    private fun fake(vararg songs: Song) = object : MusicSource { override suspend fun search(query: String) = songs.toList() }
    private val broken = object : MusicSource { override suspend fun search(query: String): List<Song> = error("offline") }

    @Test fun idIsUniqueAcrossSources() {
        assertEquals("local:1", song(SongSource.LOCAL, "1").id)
        assertEquals("youtube:1", song(SongSource.YOUTUBE, "1").id)
    }

    @Test fun mergesSourcesInOrder() = runBlocking {
        val local = song(SongSource.LOCAL, "1")
        val yt = song(SongSource.YOUTUBE, "1")
        val result = MusicSourceRegistry(listOf(fake(local), fake(yt))).search("x")
        assertEquals(listOf(local, yt), result.songs)
        assertFalse(result.failed)
    }

    @Test fun failingSourceIsSkippedAndFlagged() = runBlocking {
        val local = song(SongSource.LOCAL, "1")
        val result = MusicSourceRegistry(listOf(fake(local), broken)).search("x")
        assertEquals(listOf(local), result.songs)
        assertTrue(result.failed)
    }

    @Test fun blankQueryReturnsNothing() = runBlocking {
        val result = MusicSourceRegistry(listOf(fake(song(SongSource.LOCAL, "1")))).search("  ")
        assertTrue(result.songs.isEmpty())
    }
}
