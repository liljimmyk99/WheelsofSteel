package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.AddResult
import com.wheelsofsteel.jukebox.Shared.Model.ExplicitFilter
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplicitFilterTest {
    private val settings = HostSettings()
    private val queue = QueueManager(settings = settings)
    private fun local(id: String, title: String) = Song(SongSource.LOCAL, id, title, "A", 1000, explicit = ExplicitFilter.titleLooksExplicit(title))
    private val flagged = Song(SongSource.YOUTUBE, "abcdefghijk", "Video", "Ch", 1000, explicit = true)

    @Test fun titleTagsAreDetectedAndCleanVersionsAreNot() {
        assertTrue(ExplicitFilter.titleLooksExplicit("Song (Explicit)"))
        assertTrue(ExplicitFilter.titleLooksExplicit("Song [explicit version]"))
        assertFalse(ExplicitFilter.titleLooksExplicit("Song (Clean)"))
        assertFalse(ExplicitFilter.titleLooksExplicit("Song (Non-Explicit)"))
        assertFalse(ExplicitFilter.titleLooksExplicit("Explicit Lyrics Are Fun")) // not tagged in brackets
    }

    @Test fun offByDefaultSoNothingIsBlocked() {
        assertTrue(queue.add(flagged, "t", "n") is AddResult.Added)
    }

    @Test fun whenOnBlocksFlaggedYouTubeAndTaggedLocalSongsButNotOthers() {
        settings.setExplicitFilterEnabled(true)
        assertEquals(AddResult.Explicit, queue.add(flagged, "t", "n"))
        assertEquals(AddResult.Explicit, queue.add(local("1", "Song (Explicit)"), "t", "n"))
        assertTrue(queue.add(local("2", "Song"), "t", "n") is AddResult.Added)
        assertTrue(queue.blocks(flagged))
    }

    @Test fun turningItOnRemovesExplicitSongsAlreadyQueued() {
        queue.add(flagged, "t", "n")
        queue.add(local("2", "Song"), "t", "n")
        settings.setExplicitFilterEnabled(true)
        queue.removeBlocked()
        assertEquals(listOf("2"), queue.entries.map { it.song.sourceId })
    }
}
