package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.QuotaExceededException
import com.wheelsofsteel.jukebox.Shared.Service.QuotaGuard
import com.wheelsofsteel.jukebox.Shared.Service.YouTubeMusicSource
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeMusicSourceTest {
    private val searchJson = """{"items":[
      {"id":{"videoId":"abc"},"snippet":{"title":"Tom &amp; Jerry &#39;Live&#39;","channelTitle":"Chan","thumbnails":{"default":{"url":"http://t/1.jpg"}}}},
      {"id":{"videoId":"live1"},"snippet":{"title":"Stream","channelTitle":"Chan"}},
      {"id":{"kind":"channel"},"snippet":{"title":"no video id"}}]}"""
    private val videosJson = """{"items":[
      {"id":"abc","contentDetails":{"duration":"PT3M25S"}},
      {"id":"live1","contentDetails":{"duration":"P0D"}}]}"""
    private val urls = mutableListOf<String>()
    private val fakeGet = { url: String -> urls += url; if ("/search?" in url) searchJson else videosJson }

    @Test fun searchReturnsPlayableSongsWithLengthsAndCleanTitles() = runBlocking {
        val songs = YouTubeMusicSource("KEY", get = fakeGet).search("tom jerry")
        val song = songs.single() // the live stream (length 0) and the non-video are dropped
        assertEquals(SongSource.YOUTUBE, song.source)
        assertEquals("youtube:abc", song.id)
        assertEquals("Tom & Jerry 'Live'", song.title)
        assertEquals(205_000L, song.durationMs)
        assertEquals("http://t/1.jpg", song.thumbnailUrl)
    }

    @Test fun requestsOnlyEmbeddableMusicVideosAndEncodesTheQuery() = runBlocking {
        YouTubeMusicSource("KEY", get = fakeGet).search("a&b c")
        val search = urls.first()
        assertTrue(search, "videoEmbeddable=true" in search && "videoCategoryId=10" in search && "type=video" in search)
        assertTrue(search, "q=a%26b+c" in search && "key=KEY" in search)
        assertTrue(urls[1], "/videos?" in urls[1] && "id=abc,live1" in urls[1])
    }

    @Test fun shortQueriesCostNothing() = runBlocking {
        assertTrue(YouTubeMusicSource("KEY", get = fakeGet).search("ab").isEmpty())
        assertTrue(urls.isEmpty())
    }

    @Test fun quotaStopsSearchesAfterTheDailyBudget() = runBlocking {
        val source = YouTubeMusicSource("KEY", QuotaGuard(202), fakeGet) // room for exactly two searches (101 each)
        source.search("abc"); source.search("abc")
        val failed = runCatching { source.search("abc") }.exceptionOrNull()
        assertTrue(failed is QuotaExceededException)
        assertEquals(4, urls.size)
    }

    @Test fun quotaResetsOnANewDay() {
        var day = LocalDate.of(2026, 12, 21)
        val guard = QuotaGuard(100) { day }
        assertTrue(guard.tryCharge(100))
        assertFalse(guard.tryCharge(1))
        day = day.plusDays(1)
        assertTrue(guard.tryCharge(100))
    }

    @Test fun noResultsMeansNoSecondRequest() = runBlocking {
        val source = YouTubeMusicSource("KEY", get = { url -> urls += url; """{"items":[]}""" })
        assertTrue(source.search("nothing here").isEmpty())
        assertEquals(1, urls.size)
    }
}
