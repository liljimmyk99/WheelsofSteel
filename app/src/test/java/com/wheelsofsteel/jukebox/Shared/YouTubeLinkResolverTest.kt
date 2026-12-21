package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.YouTubeLinkResolver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeLinkResolverTest {
    private val id = "dQw4w9WgXcQ"
    private fun videos(embeddable: Boolean = true, duration: String = "PT3M25S") = """{"items":[{"id":"$id",
      "snippet":{"title":"Song","channelTitle":"Chan","thumbnails":{"default":{"url":"http://t/1.jpg"}}},
      "contentDetails":{"duration":"$duration"},"status":{"embeddable":$embeddable}}]}"""

    @Test fun findsTheVideoIdInCommonLinkShapes() {
        listOf(
            "https://www.youtube.com/watch?v=$id", "https://youtube.com/watch?feature=share&v=$id&list=PL1",
            "https://m.youtube.com/watch?v=$id", "https://music.youtube.com/watch?v=$id", "https://youtu.be/$id?si=abc",
            "https://www.youtube.com/shorts/$id", "https://www.youtube.com/embed/$id", "https://www.youtube.com/live/$id", " http://youtu.be/$id ",
        ).forEach { assertEquals(it, id, YouTubeLinkResolver.videoId(it)) }
    }

    @Test fun rejectsOtherSitesBadIdsAndNonLinks() {
        listOf(
            "https://evil.com/watch?v=$id", "https://youtube.com.evil.com/watch?v=$id", "https://www.youtube.com/watch?v=short",
            "https://www.youtube.com/playlist?list=PL1", "ftp://youtu.be/$id", "not a link", "javascript:alert(1)", "",
        ).forEach { assertNull(it, YouTubeLinkResolver.videoId(it)) }
    }

    @Test fun parsesTitleArtistLengthAndThumbnail() {
        val song = YouTubeLinkResolver.parse(videos())!!
        assertEquals("youtube:$id", song.id)
        assertEquals(SongSource.YOUTUBE, song.source)
        assertEquals("Song", song.title)
        assertEquals(205_000L, song.durationMs)
        assertEquals("http://t/1.jpg", song.thumbnailUrl)
    }

    @Test fun ageRestrictedVideosAreMarkedExplicit() {
        assertEquals(false, YouTubeLinkResolver.parse(videos())!!.explicit)
        val restricted = videos().replace("\"contentDetails\":{", "\"contentDetails\":{\"contentRating\":{\"ytRating\":\"ytAgeRestricted\"},")
        assertEquals(true, YouTubeLinkResolver.parse(restricted)!!.explicit)
    }

    @Test fun refusesVideosThatCannotPlayInTheEmbeddedPlayerOrAreLive() {
        assertNull(YouTubeLinkResolver.parse(videos(embeddable = false)))
        assertNull(YouTubeLinkResolver.parse(videos(duration = "P0D")))
        assertNull(YouTubeLinkResolver.parse("""{"items":[]}"""))
    }

    @Test fun resolveAsksForThatOneVideoWithTheKey() = runBlocking {
        var url = ""
        val song = YouTubeLinkResolver("KEY") { url = it; videos() }.resolve(id)
        assertEquals("Song", song?.title)
        assertEquals(true, "id=$id" in url && "key=KEY" in url)
    }
}
