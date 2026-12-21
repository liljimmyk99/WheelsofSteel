package com.wheelsofsteel.jukebox.Shared

import com.wheelsofsteel.jukebox.Shared.Model.ErrorResponse
import com.wheelsofsteel.jukebox.Shared.Model.JoinRequest
import com.wheelsofsteel.jukebox.Shared.Model.JoinResponse
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.LibraryPage
import com.wheelsofsteel.jukebox.Shared.Model.LinkRequest
import com.wheelsofsteel.jukebox.Shared.Model.SearchResponse
import com.wheelsofsteel.jukebox.Shared.Model.SkipRequest
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import com.wheelsofsteel.jukebox.Shared.Service.BrowsableSource
import com.wheelsofsteel.jukebox.Shared.Service.MusicSource
import com.wheelsofsteel.jukebox.Shared.Service.MusicSourceRegistry
import com.wheelsofsteel.jukebox.Shared.Service.PlaybackManager
import com.wheelsofsteel.jukebox.Shared.Service.QueueManager
import com.wheelsofsteel.jukebox.Shared.Service.YouTubeLinkResolver
import com.wheelsofsteel.jukebox.Shared.Model.AddSongRequest
import com.wheelsofsteel.jukebox.Shared.Model.VoteRequest
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import com.wheelsofsteel.jukebox.Shared.Service.HostSettings
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager
import com.wheelsofsteel.jukebox.Shared.Service.jukeboxModule
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JukeboxServerTest {
    private val manager = SessionManager(newCode = { "AB3K" })
    private val song = Song(SongSource.LOCAL, "1", "Hey", "Band", 1000)
    private val source = object : MusicSource { override suspend fun search(query: String) = listOf(song) }
    private val settings = HostSettings()
    private val queue = QueueManager(settings = settings)
    private var youtubeReply = { _: String -> "{\"items\":[{\"id\":\"dQw4w9WgXcQ\",\"snippet\":{\"title\":\"Song\",\"channelTitle\":\"C\"},\"contentDetails\":{\"duration\":\"PT1M\"},\"status\":{\"embeddable\":true}}]}" }
    private val youtube = YouTubeLinkResolver("KEY") { youtubeReply(it) }
    private val library = object : BrowsableSource {
        override suspend fun search(query: String) = emptyList<Song>()
        override suspend fun browse(offset: Int, limit: Int) = (offset until minOf(offset + limit, 120)).map { Song(SongSource.LOCAL, "$it", "T$it", "A", 1000) }
    }
    private val assets = mapOf("guest/index.html" to "<html>hi</html>", "guest/app.css" to "body{}")

    private val playback = PlaybackManager(queue, settings)

    private fun server(withPlayback: Boolean = false, block: suspend ApplicationTestBuilder.(HttpClient) -> Unit) = runBlocking {
        testApplication {
            application { jukeboxModule(manager, MusicSourceRegistry(listOf(source)), queue, library, youtube, playback.takeIf { withPlayback }) { path -> assets[path]?.byteInputStream() } }
            val client = createClient {
                install(ContentNegotiation) { json() }
                install(WebSockets)
            }
            block(client)
        }
    }

    private suspend fun HttpClient.join(code: String, name: String, deviceId: String = "") =
        post("/api/join") { contentType(ContentType.Application.Json); setBody(JoinRequest(code, name, deviceId)) }

    @Test fun servesIndexAndAssetsWithContentType() = server { client ->
        assertEquals("<html>hi</html>", client.get("/").bodyAsText())
        assertTrue(client.get("/app.css").contentType()?.match(ContentType.Text.CSS) == true)
        assertEquals(HttpStatusCode.NotFound, client.get("/missing.js").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/..%2Fsecret").status)
    }

    @Test fun joinReturnsTokenOrTypedError() = server { client ->
        assertEquals(HttpStatusCode.Gone, client.join("AB3K", "Dev").status)
        manager.start()
        assertEquals(HttpStatusCode.NotFound, client.join("ZZZZ", "Dev").status)
        assertEquals(HttpStatusCode.BadRequest, client.join("AB3K", " ").status)
        val ok = client.join("ab3k", "Dev")
        assertEquals(HttpStatusCode.OK, ok.status)
        assertTrue(ok.body<JoinResponse>().token.isNotEmpty())
        assertEquals("invalid_name", client.join("AB3K", "").body<ErrorResponse>().error)
    }

    @Test fun joinRejectsGuestsOverTheCap() = server { client ->
        manager.start()
        repeat(JukeboxConfig.MAX_GUESTS) { assertEquals(HttpStatusCode.OK, client.join("AB3K", "g$it").status) }
        assertEquals(HttpStatusCode.Conflict, client.join("AB3K", "extra").status)
    }

    @Test fun websocketRejectsBadToken() = server { client ->
        manager.start()
        client.webSocket("/ws?token=nope") {
            val reason = withTimeout(5000) { closeReason.await() }
            assertEquals(io.ktor.websocket.CloseReason.Codes.VIOLATED_POLICY.code, reason?.code)
        }
    }

    @Test fun websocketPushesJoinsAndSessionEnd() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        client.webSocket("/ws?token=$token") {
            assertEquals("""{"type":"session","guests":1}""", (incoming.receive() as Frame.Text).readText())
            assertEquals("""{"items":[],"type":"queue","locked":false,"myCount":0,"limit":0,"slotFreesInMs":null,"mineIsNext":false}""", (incoming.receive() as Frame.Text).readText())
            client.join("AB3K", "Sam")
            assertEquals("""{"type":"session","guests":2}""", withTimeout(2000) { (incoming.receive() as Frame.Text).readText() })
            manager.end()
            assertEquals("""{"type":"ended"}""", withTimeout(2000) { (incoming.receive() as Frame.Text).readText() })
        }
    }

    @Test fun guestsGetTheThemeOnConnectAndWhenTheHostChangesIt() = runBlocking {
        testApplication {
            application { jukeboxModule(manager, MusicSourceRegistry(listOf(source)), queue, settings = settings) { path -> assets[path]?.byteInputStream() } }
            val client = createClient { install(ContentNegotiation) { json() }; install(WebSockets) }
            manager.start()
            val token = client.join("AB3K", "Dev").body<JoinResponse>().token
            client.webSocket("/ws?token=$token") {
                suspend fun untilTheme(wire: String) { while (withTimeout(2000) { (incoming.receive() as Frame.Text).readText() } != """{"theme":"$wire","type":"theme"}""") Unit }
                untilTheme("modern")
                settings.setTheme(ThemeId.NEON)
                untilTheme("neon")
            }
        }
    }

    @Test fun guestsGetNowPlayingOnConnectAndOnEveryChange() = server(withPlayback = true) { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        client.webSocket("/ws?token=$token") {
            suspend fun next() = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            incoming.receive(); incoming.receive() // session + queue
            assertTrue(next().contains("\"song\":null"))
            queue.add(song, "t", "Dev")
            playback.advance()
            // Queue pushes are mixed in, so read until the matching now playing frame shows up.
            suspend fun untilNowPlaying(playing: Boolean) { while (!next().let { it.contains("\"type\":\"nowplaying\"") && it.contains("\"isPlaying\":$playing") }) Unit }
            untilNowPlaying(true)
            playback.setPlaying(false)
            untilNowPlaying(false)
        }
    }

    @Test fun fiftyGuestsAllReceiveABroadcast() = server { client ->
        manager.start()
        val tokens = (1..JukeboxConfig.MAX_GUESTS - 1).map { client.join("AB3K", "g$it").body<JoinResponse>().token }
        val received = java.util.concurrent.atomic.AtomicInteger()
        val jobs = tokens.map { token ->
            kotlinx.coroutines.GlobalScope.let { scope ->
                scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                    client.webSocket("/ws?token=$token") {
                        incoming.receive() // initial session
                        incoming.receive() // initial queue
                        withTimeout(5000) { incoming.receive() }
                        received.incrementAndGet()
                    }
                }
            }
        }
        kotlinx.coroutines.delay(1000)
        client.join("AB3K", "the fiftieth")
        jobs.forEach { it.join() }
        assertEquals(tokens.size, received.get())
    }

    @Test fun searchNeedsAValidTokenAndReturnsSongs() = server { client ->
        manager.start()
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/search?q=hey").status)
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        assertEquals(listOf(song), client.get("/api/search?q=hey&token=$token").body<SearchResponse>().songs)
    }

    @Test fun addingASongPushesTheQueueWithWhoAddedAndNoToken() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        suspend fun add(t: String) = client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(t, song)) }
        assertEquals(HttpStatusCode.Unauthorized, add("nope").status)
        client.webSocket("/ws?token=$token") {
            incoming.receive(); incoming.receive() // session + empty queue
            assertEquals(HttpStatusCode.Created, add(token).status)
            val pushed = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            assertTrue(pushed, pushed.contains("\"addedBy\":\"Dev\"") && pushed.contains("\"startsInMs\":0"))
            assertTrue(pushed, !pushed.contains(token))
        }
        assertEquals(HttpStatusCode.Conflict, add(token).status)
    }

    @Test fun votesAreStoredPerGuestAndPushedWithOwnVote() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        val other = client.join("AB3K", "Sam").body<JoinResponse>().token
        client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(token, song)) }
        val entryId = queue.entries.single().id
        suspend fun vote(t: String, id: String, v: Int) =
            client.post("/api/vote") { contentType(ContentType.Application.Json); setBody(VoteRequest(t, id, v)) }
        assertEquals(HttpStatusCode.Unauthorized, vote("nope", entryId, 1).status)
        assertEquals(HttpStatusCode.NotFound, vote(token, "missing", 1).status)
        client.webSocket("/ws?token=$token") {
            incoming.receive(); incoming.receive() // session + queue
            assertEquals(HttpStatusCode.NoContent, vote(token, entryId, 1).status)
            val mine = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            assertTrue(mine, mine.contains("\"score\":1") && mine.contains("\"myVote\":1"))
            vote(other, entryId, 1) // someone else's vote changes the score but not my own vote
            val after = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            assertTrue(after, after.contains("\"score\":2") && after.contains("\"myVote\":1"))
        }
    }

    @Test fun libraryPagesNeedATokenAndEndWithNoNextOffset() = server { client ->
        manager.start()
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/library").status)
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        val first = client.get("/api/library?token=$token").body<LibraryPage>()
        assertEquals(JukeboxConfig.LIBRARY_PAGE_SIZE, first.songs.size)
        assertEquals(JukeboxConfig.LIBRARY_PAGE_SIZE, first.next)
        val last = client.get("/api/library?token=$token&offset=100").body<LibraryPage>()
        assertEquals(20, last.songs.size)
        assertEquals(null, last.next)
    }

    @Test fun pastedYouTubeLinkIsResolvedOrRefusedWithATypedError() = server { client ->
        manager.start()
        suspend fun link(t: String, url: String) = client.post("/api/link") { contentType(ContentType.Application.Json); setBody(LinkRequest(t, url)) }
        assertEquals(HttpStatusCode.Unauthorized, link("nope", "https://youtu.be/dQw4w9WgXcQ").status)
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        assertEquals("invalid_link", link(token, "https://example.com/x").body<ErrorResponse>().error)
        val ok = link(token, "https://youtu.be/dQw4w9WgXcQ")
        assertEquals(HttpStatusCode.OK, ok.status)
        assertEquals("youtube:dQw4w9WgXcQ", ok.body<Song>().id)
        youtubeReply = { """{"items":[]}""" }
        assertEquals(HttpStatusCode.NotFound, link(token, "https://youtu.be/dQw4w9WgXcQ").status)
        youtubeReply = { error("offline") }
        assertEquals(HttpStatusCode.BadGateway, link(token, "https://youtu.be/dQw4w9WgXcQ").status)
    }

    @Test fun lockedQueueAnswers423AndPushesTheLockToGuests() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        client.webSocket("/ws?token=$token") {
            incoming.receive(); incoming.receive() // session + queue
            queue.setLocked(true)
            assertTrue(withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }.contains("\"locked\":true"))
            val refused = client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(token, song)) }
            assertEquals(HttpStatusCode.Locked, refused.status)
            assertEquals("queue_locked", refused.body<ErrorResponse>().error)
        }
    }

    @Test fun fairPlayLimitAnswers409AndPushesTheGuestsCount() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        settings.setFairPlayEnabled(true); settings.setMaxSongsPerGuest(1)
        client.webSocket("/ws?token=$token") {
            incoming.receive(); incoming.receive() // session + queue
            assertEquals(HttpStatusCode.Created, client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(token, song)) }.status)
            val pushed = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            assertTrue(pushed, pushed.contains("\"myCount\":1") && pushed.contains("\"limit\":1") && pushed.contains("\"slotFreesInMs\":0") && pushed.contains("\"mineIsNext\":true"))
            val other = Song(SongSource.LOCAL, "2", "Second", "Band", 1000)
            val refused = client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(token, other)) }
            assertEquals(HttpStatusCode.Conflict, refused.status)
            assertEquals("limit_reached", refused.body<ErrorResponse>().error)
        }
    }

    @Test fun hostRemoveAndPinReachGuestsWithinTwoSeconds() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        val other = Song(SongSource.LOCAL, "2", "Second", "Band", 1000)
        queue.add(song, "t", "Dev"); queue.add(other, "t", "Dev")
        client.webSocket("/ws?token=$token") {
            incoming.receive(); incoming.receive() // session + queue
            queue.pinToNext(queue.entries.last().id)
            val pinned = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            assertTrue(pinned, pinned.indexOf("Second") < pinned.indexOf("Hey"))
            queue.remove(queue.entries.first().id)
            val removed = withTimeout(2000) { (incoming.receive() as Frame.Text).readText() }
            assertTrue(removed, !removed.contains("Second") && removed.contains("Hey"))
        }
    }

    @Test fun lockedRoomAnswers423AndKickedDeviceAnswers403() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev", "dev-1").body<JoinResponse>().token
        manager.setRoomLocked(true)
        val locked = client.join("AB3K", "Sam")
        assertEquals(HttpStatusCode.Locked, locked.status)
        assertEquals("room_locked", locked.body<ErrorResponse>().error)
        manager.setRoomLocked(false)
        manager.kick(token)
        val kicked = client.join("AB3K", "Dev", "dev-1")
        assertEquals(HttpStatusCode.Forbidden, kicked.status)
        assertEquals("kicked", kicked.body<ErrorResponse>().error)
    }

    @Test fun mutedGuestCannotAddOrVote() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        queue.add(song, "other", "Sam")
        manager.setMuted(token, true)
        val add = client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(token, Song(SongSource.LOCAL, "9", "New", "A", 1000))) }
        assertEquals(HttpStatusCode.Forbidden, add.status)
        assertEquals("muted", add.body<ErrorResponse>().error)
        val vote = client.post("/api/vote") { contentType(ContentType.Application.Json); setBody(VoteRequest(token, queue.entries.single().id, 1)) }
        assertEquals(HttpStatusCode.Forbidden, vote.status)
        manager.setMuted(token, false)
        assertEquals(HttpStatusCode.Created, client.post("/api/queue") { contentType(ContentType.Application.Json); setBody(AddSongRequest(token, Song(SongSource.LOCAL, "9", "New", "A", 1000))) }.status)
    }

    @Test fun skipVotesReachThePercentThenSkipAndEachGuestSeesOwnVote() = server(withPlayback = true) { client ->
        manager.start()
        val a = client.join("AB3K", "A").body<JoinResponse>().token
        val b = client.join("AB3K", "B").body<JoinResponse>().token
        suspend fun skip(token: String, vote: Boolean = true) = client.post("/api/skip") { contentType(ContentType.Application.Json); setBody(SkipRequest(token, vote)) }
        settings.setSkipVoteEnabled(true)
        assertEquals("nothing_playing", skip(a).body<ErrorResponse>().error)
        settings.setSkipVoteEnabled(false)
        queue.add(song, "x", "X"); queue.add(song.copy(sourceId = "2"), "x", "X")
        playback.advance()
        assertEquals("skip_vote_disabled", skip(a).body<ErrorResponse>().error)
        settings.setSkipVoteEnabled(true) // 50% of 2 guests = 1 vote
        manager.setMuted(b, true)
        assertEquals(HttpStatusCode.Forbidden, skip(b).status)
        settings.setSkipVotePercent(100)
        client.webSocket("/ws?token=$a") {
            assertEquals(HttpStatusCode.NoContent, skip(a).status)
            val pushed = withTimeout(2000) { var text: String; do { text = (incoming.receive() as Frame.Text).readText() } while (!text.contains("\"iVotedSkip\":true")); text }
            assertTrue(pushed, pushed.contains("\"skipVotes\":1") && pushed.contains("\"skipNeeded\":2") && !pushed.contains(b))
        }
        assertEquals("1", playback.state.value.entry?.song?.sourceId)
        settings.setSkipVotePercent(50)
        assertEquals(HttpStatusCode.NoContent, skip(a).status)
        assertEquals("2", playback.state.value.entry?.song?.sourceId)
    }

    @Test fun kickedGuestGetsKickedMessageAndSocketClosesWhileSongsGoAway() = server { client ->
        manager.start()
        val token = client.join("AB3K", "Dev").body<JoinResponse>().token
        val stayer = client.join("AB3K", "Sam").body<JoinResponse>().token
        queue.add(song, token, "Dev")
        client.webSocket("/ws?token=$token") {
            incoming.receive(); incoming.receive() // session + queue
            manager.kick(token)
            queue.removeByToken(token)
            val texts = mutableListOf<String>()
            withTimeout(2000) { for (frame in incoming) if (frame is Frame.Text) texts += frame.readText() }
            assertTrue(texts.contains("""{"type":"kicked"}"""))
        }
        assertTrue(queue.entries.isEmpty())
        assertTrue(manager.isValidToken(stayer))
    }
}
