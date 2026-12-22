package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.PlayTimeEstimate
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.AutoplaySource
import com.wheelsofsteel.jukebox.Shared.Service.BrowsableSource
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.PlaybackManager
import com.wheelsofsteel.jukebox.Shared.Service.ShuffleLibraryAutoplay
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.SkipVoteResult
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackManagerTest {
    private var clock = 0L
    private var ids = 0
    private val queue = QueueManager(now = { clock }, newId = { "e${ids++}" })
    private val playback = PlaybackManager(queue, now = { clock })
    private fun add(id: String, ms: Long = 10_000) = queue.add(Song(SongSource.LOCAL, id, "T$id", "A", ms), "tok", "Dev")

    @Test fun popNextTakesTheHeadAndItsVotes() {
        add("1"); add("2")
        val first = queue.entries.first()
        queue.vote(first.id, "g", 1)
        assertEquals("1", queue.popNext()?.song?.sourceId)
        assertEquals(listOf("2"), queue.entries.map { it.song.sourceId })
        assertTrue(queue.state.value.votes.isEmpty())
        queue.popNext()
        assertNull(queue.popNext())
    }

    @Test fun advancePlaysQueueInOrderThenGoesIdle() {
        add("1"); add("2")
        assertEquals("1", playback.advance()?.song?.sourceId)
        assertTrue(playback.state.value.isPlaying)
        assertEquals("2", playback.peekNext()?.song?.sourceId)
        playback.advance()
        assertNull(playback.advance())
        assertFalse(playback.state.value.isPlaying)
        assertNull(playback.state.value.entry)
    }

    @Test fun startIfIdleOnlyStartsWhenNothingPlays() {
        playback.startIfIdle()
        assertNull(playback.state.value.entry)
        add("1"); add("2")
        playback.startIfIdle()
        playback.startIfIdle() // already playing, must not skip song 1
        assertEquals("1", playback.state.value.entry?.song?.sourceId)
    }

    @Test fun pauseKeepsPositionAndResumeContinuesFromIt() {
        add("1")
        playback.advance()
        clock = 4_000
        playback.setPlaying(false)
        clock = 9_000 // paused time must not count
        assertEquals(4_000, playback.state.value.positionAt(clock))
        playback.setPlaying(true)
        clock = 10_000
        assertEquals(5_000, playback.state.value.positionAt(clock))
        assertEquals(5_000, playback.state.value.remainingAt(clock))
    }

    @Test fun failSkipsToTheNextSongWithANotice() {
        add("1"); add("2")
        playback.advance()
        playback.fail("stale-id", "ignored") // a late report for an old song changes nothing
        assertEquals("1", playback.state.value.entry?.song?.sourceId)
        playback.fail(playback.state.value.entry!!.id, "skipped")
        assertEquals("2", playback.state.value.entry?.song?.sourceId)
        assertEquals("skipped", playback.state.value.notice)
        playback.clearNotice()
        assertNull(playback.state.value.notice)
    }

    @Test fun estimatesAddTheRemainingTimeOfTheCurrentSong() {
        add("1", 10_000); add("2", 20_000)
        assertEquals(listOf(7_000L, 17_000L), PlayTimeEstimate.startsInMs(queue.entries, currentRemainingMs = 7_000))
    }

    @Test fun leavingTheAppPausesYouTubeButNotLocalSongs() {
        add("1")
        queue.add(Song(SongSource.YOUTUBE, "abcdefghijk", "Video", "Ch", 5_000), "tok", "Dev")
        playback.advance()
        playback.pauseIfYouTube()
        assertTrue(playback.state.value.isPlaying) // local keeps playing
        playback.advance()
        playback.pauseIfYouTube()
        assertFalse(playback.state.value.isPlaying)
    }

    private class FakeAutoplay(var song: Song? = Song(SongSource.LOCAL, "auto", "Auto", "Band", 5_000)) : AutoplaySource {
        override suspend fun next() = song
    }

    @Test fun emptyQueueFallsBackToAutoplayAndMarksIt() = runBlocking {
        playback.autoplayIfIdle(FakeAutoplay())
        val entry = playback.state.value.entry!!
        assertTrue(entry.isAutoplay)
        assertEquals("Auto", entry.song.title)
        assertTrue(playback.state.value.isPlaying)
    }

    @Test fun autoplayStaysQuietWhenSomethingPlaysIsQueuedOffOrEmpty() = runBlocking {
        val settings = HostSettings()
        val manager = PlaybackManager(queue, settings, now = { clock })
        settings.setAutoplayEnabled(false)
        manager.autoplayIfIdle(FakeAutoplay())
        assertNull(manager.state.value.entry) // off
        settings.setAutoplayEnabled(true)
        add("1")
        manager.autoplayIfIdle(FakeAutoplay())
        assertNull(manager.state.value.entry) // a guest's song is waiting, it plays first
        manager.advance()
        manager.autoplayIfIdle(FakeAutoplay(Song(SongSource.LOCAL, "x", "X", "A", 1)))
        assertEquals("1", manager.state.value.entry?.song?.sourceId) // already playing
        val noLibrary = PlaybackManager(QueueManager(), settings, now = { clock })
        noLibrary.autoplayIfIdle(FakeAutoplay(song = null))
        assertNull(noLibrary.state.value.entry) // empty library
    }

    @Test fun autoplayFollowsASongWithoutGoingIdleInBetween() = runBlocking {
        add("1")
        val first = playback.advance()!!
        playback.autoplayIfIdle(FakeAutoplay()) // the service calls this on every change, so also while a song plays
        assertEquals("1", playback.state.value.entry?.song?.sourceId)
        playback.songEnded(first.id)
        assertEquals("Auto", playback.state.value.entry?.song?.title)
        assertTrue(playback.state.value.entry!!.isAutoplay)
    }

    @Test fun aSongPickedAheadGivesWayToTheQueueTheSwitchAndTheExplicitFilter() = runBlocking {
        val settings = HostSettings()
        val queue = QueueManager(settings = settings)
        val manager = PlaybackManager(queue, settings, now = { clock })
        val explicit = FakeAutoplay(Song(SongSource.LOCAL, "e", "E (Explicit)", "A", 1_000))
        manager.autoplayIfIdle(explicit)
        manager.autoplayIfIdle(explicit)
        queue.add(Song(SongSource.LOCAL, "1", "T1", "A", 1_000), "tok", "Dev")
        assertEquals("1", manager.skip()?.song?.sourceId) // a guest's song goes first
        settings.setAutoplayEnabled(false)
        assertNull(manager.skip())
        settings.setAutoplayEnabled(true)
        manager.autoplayIfIdle(explicit)
        manager.autoplayIfIdle(explicit)
        settings.setExplicitFilterEnabled(true)
        assertNull(manager.skip())
    }

    @Test fun autoplayStopsAfterRepeatedFailuresUntilASongIsQueued() = runBlocking {
        val source = FakeAutoplay()
        playback.autoplayIfIdle(source)
        repeat(JukeboxConfig.AUTOPLAY_MAX_FAILURES) {
            playback.autoplayIfIdle(source)
            playback.fail(playback.state.value.entry!!.id, "failed $it")
            assertEquals("failed $it", playback.state.value.notice) // the next song must not wipe the reason
        }
        playback.autoplayIfIdle(source)
        assertNull(playback.state.value.entry)
        assertEquals("failed ${JukeboxConfig.AUTOPLAY_MAX_FAILURES - 1}", playback.state.value.notice)
        add("1")
        playback.startIfIdle()
        playback.skip()
        assertEquals("Auto", playback.state.value.entry?.song?.title)
    }

    @Test fun autoplaySkipsSongsBlockedAfterThePoolWasFilled() = runBlocking {
        var blocked = false
        val songs = (1..5).map { Song(SongSource.LOCAL, "$it", "T$it", "A", 1000) }
        val library = object : BrowsableSource {
            override suspend fun search(query: String) = emptyList<Song>()
            override suspend fun browse(offset: Int, limit: Int) = songs.drop(offset).take(limit)
        }
        val autoplay = ShuffleLibraryAutoplay(library, Random(2), allowed = { !(blocked && it.id == "local:3") })
        val first = autoplay.next()!!
        blocked = true
        val rest = List(4) { autoplay.next()?.id }
        assertTrue("local:3" !in rest)
    }

    @Test fun shuffleAutoplayPlaysEverySongOnceBeforeRepeating() = runBlocking {
        val songs = (1..7).map { Song(SongSource.LOCAL, "$it", "T$it", "A", 1000) }
        val library = object : BrowsableSource {
            override suspend fun search(query: String) = emptyList<Song>()
            override suspend fun browse(offset: Int, limit: Int) = songs.drop(offset).take(limit)
        }
        val autoplay = ShuffleLibraryAutoplay(library, Random(1))
        val firstRound = List(7) { autoplay.next()!!.id }
        assertEquals(songs.map { it.id }.toSet(), firstRound.toSet())
        val second = List(7) { autoplay.next()!!.id }
        assertEquals(songs.map { it.id }.toSet(), second.toSet())
        assertTrue(firstRound.last() != second.first()) // no back-to-back repeat at the reshuffle
        assertNull(ShuffleLibraryAutoplay(object : BrowsableSource {
            override suspend fun search(query: String) = emptyList<Song>()
            override suspend fun browse(offset: Int, limit: Int) = emptyList<Song>()
        }).next())
    }

    @Test fun skipPlaysTheNextSongOrGoesIdle() {
        add("1"); add("2")
        playback.advance()
        assertEquals("T2", playback.skip()?.song?.title)
        assertEquals("T2", playback.state.value.entry?.song?.title)
        assertNull(playback.skip())
        assertNull(playback.state.value.entry)
        assertFalse(playback.state.value.isPlaying)
    }

    @Test fun skipVotesNeedTheSettingAndASongAndSkipAtTheShare() {
        val guests = setOf("a", "b", "c", "d")
        assertEquals(SkipVoteResult.DISABLED, playback.castSkipVote("a", true, guests))
        playback.settings.setSkipVoteEnabled(true)
        assertEquals(SkipVoteResult.IDLE, playback.castSkipVote("a", true, guests))
        add("1"); add("2"); playback.advance()
        assertEquals(SkipVoteResult.RECORDED, playback.castSkipVote("a", true, guests))
        assertEquals(SkipVoteResult.RECORDED, playback.castSkipVote("a", true, guests)) // same guest twice counts once
        assertEquals(setOf("a"), playback.skipVoters.value)
        playback.castSkipVote("a", false, guests)
        assertTrue(playback.skipVoters.value.isEmpty())
        playback.castSkipVote("a", true, guests)
        assertEquals(SkipVoteResult.SKIPPED, playback.castSkipVote("b", true, guests)) // 2 of 4 = 50%
        assertEquals("T2", playback.state.value.entry?.song?.title)
        assertTrue(playback.skipVoters.value.isEmpty()) // votes do not carry to the next song
    }

    @Test fun skipVotesOfKickedGuestsDoNotCount() {
        playback.settings.setSkipVoteEnabled(true)
        add("1"); playback.advance()
        playback.castSkipVote("gone", true, setOf("gone", "a", "b"))
        assertEquals(SkipVoteResult.RECORDED, playback.castSkipVote("a", true, setOf("a", "b", "c"))) // gone no longer a guest: 1 of 2 needed
    }

    @Test fun pauseAndResumeKeepThePosition() {
        add("1")
        playback.advance()
        clock = 4000
        playback.setPlaying(false)
        clock = 9000
        assertEquals(4000, playback.state.value.positionAt(clock))
        playback.setPlaying(true)
        assertTrue(playback.state.value.isPlaying)
    }

    @Test fun lateYouTubeReportsForAnOldSongAreIgnored() {
        queue.add(Song(SongSource.YOUTUBE, "yt", "Video", "Channel", 60_000), "tok", "Dev")
        add("1"); add("2")
        val video = playback.advance()!!
        assertTrue(playback.state.value.isPlaying)
        playback.youTubeState(video.id, playing = true, positionMs = 5_000)
        assertEquals(5_000, playback.state.value.positionMs)
        playback.skip() // song 1 starts; the video's player is still closing
        playback.youTubeState(video.id, playing = false, positionMs = 6_000)
        assertTrue("a closing YouTube player must not pause the next song", playback.state.value.isPlaying)
        playback.songEnded(video.id)
        assertEquals("1", playback.state.value.entry?.song?.sourceId) // no second skip
        assertEquals(listOf("2"), queue.entries.map { it.song.sourceId })
    }

    @Test fun youTubeReportsForTheCurrentSongStillApply() {
        queue.add(Song(SongSource.YOUTUBE, "yt", "Video", "Channel", 60_000), "tok", "Dev")
        add("1")
        val video = playback.advance()!!
        playback.youTubeState(video.id, playing = false, positionMs = 7_000)
        assertFalse(playback.state.value.isPlaying)
        playback.songEnded(video.id)
        assertEquals("1", playback.state.value.entry?.song?.sourceId)
    }

    @Test fun emptyingTheLocalPlayerIsNotASongEnding() {
        add("1")
        queue.add(Song(SongSource.YOUTUBE, "yt", "Video", "Channel", 60_000), "tok", "Dev")
        val local = playback.advance()!!
        playback.skip() // the YouTube song starts; the service empties the local player, which reports ENDED with no item
        playback.songEnded(null)
        playback.songEnded(local.id)
        assertEquals("yt", playback.state.value.entry?.song?.sourceId)
    }
}
