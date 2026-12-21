package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.NowPlaying.Model.NowPlayingState
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.PlaybackManager
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NowPlayingStateTest {
    private var clock = 0L
    private val queue = QueueManager(now = { clock })
    private val playback = PlaybackManager(queue, now = { clock })
    private fun add(id: String) = queue.add(Song(SongSource.LOCAL, id, "T$id", "A$id", 100_000), "tok", "Dev")
    private fun state() = NowPlayingState.from(playback.state.value, queue.state.value, clock)

    @Test fun idleShowsOnlyTheUpNextList() {
        val idle = state()
        assertNull(idle.title)
        assertEquals(0f, idle.progress, 0f)
    }

    @Test fun showsCurrentSongProgressAndOnlyTheNextThree() {
        (1..6).forEach { add("$it") }
        playback.advance()
        clock = 25_000
        val s = state()
        assertEquals("T1", s.title)
        assertEquals(0.25f, s.progress, 0.001f)
        assertEquals(listOf("T2", "T3", "T4"), s.upNext.map { it.title })
    }

    @Test fun pausedProgressStaysPutAndNoticeIsCarried() {
        add("1"); add("2")
        playback.advance()
        clock = 10_000
        playback.setPlaying(false)
        clock = 50_000
        playback.fail(playback.state.value.entry!!.id, "oops")
        assertEquals("oops", state().notice)
        assertEquals(0L, state().positionMs) // new song, fresh position
    }

    @Test fun clockFormatsMinutesAndHours() {
        assertEquals("0:00", NowPlayingState.clock(-5))
        assertEquals("3:07", NowPlayingState.clock(187_000))
        assertEquals("1:01:01", NowPlayingState.clock(3_661_000))
    }
}
