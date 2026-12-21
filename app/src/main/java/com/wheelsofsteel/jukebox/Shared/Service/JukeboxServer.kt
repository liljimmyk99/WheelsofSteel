package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import com.wheelsofsteel.jukebox.Shared.Model.ThemeUpdate
import com.wheelsofsteel.jukebox.Shared.Model.AddResult
import com.wheelsofsteel.jukebox.Shared.Model.AddSongRequest
import com.wheelsofsteel.jukebox.Shared.Model.ErrorResponse
import com.wheelsofsteel.jukebox.Shared.Model.FairPlay
import com.wheelsofsteel.jukebox.Shared.Model.NextUp
import com.wheelsofsteel.jukebox.Shared.Model.JoinRequest
import com.wheelsofsteel.jukebox.Shared.Model.JoinResponse
import com.wheelsofsteel.jukebox.Shared.Model.JoinResult
import com.wheelsofsteel.jukebox.Shared.Model.LibraryPage
import com.wheelsofsteel.jukebox.Shared.Model.LinkRequest
import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.NowPlayingUpdate
import com.wheelsofsteel.jukebox.Shared.Model.Ordering
import com.wheelsofsteel.jukebox.Shared.Model.PlayTimeEstimate
import com.wheelsofsteel.jukebox.Shared.Model.QueueUpdate
import com.wheelsofsteel.jukebox.Shared.Model.SearchResponse
import com.wheelsofsteel.jukebox.Shared.Model.SessionUpdate
import com.wheelsofsteel.jukebox.Shared.Model.SkipRequest
import com.wheelsofsteel.jukebox.Shared.Model.SkipVote
import com.wheelsofsteel.jukebox.Shared.Model.VoteRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.defaultForFilePath
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.send
import java.io.InputStream
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The tablet's embedded web server (Ktor CIO): serves the guest web app from assets, accepts joins
 * (`POST /api/join`), searches the music sources (`GET /api/search`) and pushes session changes over `GET /ws`. Created and stopped by
 * [JukeboxForegroundService]. [openAsset] returns a file from the bundled guest site, or null.
 */
class JukeboxServer(
    private val sessionManager: SessionManager,
    private val openAsset: (String) -> InputStream?,
    private val musicSources: MusicSourceRegistry = MusicSourceRegistry(),
    private val queue: QueueManager = QueueManager(),
    private val library: BrowsableSource? = null,
    private val youtube: YouTubeLinkResolver? = null,
    private val playback: PlaybackManager? = null,
    private val settings: HostSettings? = null,
    private val port: Int = JukeboxConfig.SERVER_PORT,
) {
    private var engine: io.ktor.server.engine.EmbeddedServer<*, *>? = null

    /** Starts listening on all interfaces without blocking. Throws if the port is taken. */
    fun start() {
        engine = embeddedServer(CIO, port = port, host = "0.0.0.0") {
            jukeboxModule(sessionManager, musicSources, queue, library, youtube, playback, settings, openAsset)
        }.start(wait = false)
    }

    /** Stops the server and drops open connections. */
    fun stop() {
        engine?.stop(gracePeriodMillis = 0, timeoutMillis = 500)
        engine = null
    }
}

/** Routes and plugins of the server; separate from [JukeboxServer] so tests can mount it in `testApplication`. */
fun Application.jukeboxModule(
    sessionManager: SessionManager,
    musicSources: MusicSourceRegistry = MusicSourceRegistry(),
    queue: QueueManager = QueueManager(),
    library: BrowsableSource? = null,
    youtube: YouTubeLinkResolver? = null,
    playback: PlaybackManager? = null,
    settings: HostSettings? = null,
    openAsset: (String) -> InputStream?,
) {
    val hub = GuestHub()
    install(ContentNegotiation) { json() }
    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 15.seconds
    }

    // Push every session change (a guest joined, session ended) to all connected guests.
    launch {
        sessionManager.session.collect { session ->
            if (session == null) {
                queue.clear()
                hub.broadcast(Json.encodeToString(SessionUpdate("ended")))
                hub.closeAll()
            } else {
                hub.kickUnknown(session.guests.map { it.token }.toSet(), Json.encodeToString(SessionUpdate("kicked")))
                hub.broadcast(Json.encodeToString(SessionUpdate("session", session.guests.size)))
            }
        }
    }

    // Push the whole queue on every change; at party scale (<= 200 rows) this is simplest and well inside 2 s.
    launch { queue.state.collect { hub.broadcastPerGuest { token -> queueJson(queue, playback, token) } } }

    // The host changing the limit changes every guest's count line.
    launch { queue.fairPlayLimitChanges().collect { hub.broadcastPerGuest { token -> queueJson(queue, playback, token) } } }

    // Estimates depend on the current song, so a song change or a pause re-sends the queue too.
    playback?.let { manager ->
        launch {
            manager.state.map { it.entry?.id to it.isPlaying }.distinctUntilChanged()
                .collect { hub.broadcastPerGuest { token -> queueJson(queue, playback, token) } }
        }
    }

    // Guests mirror the tablet: push every change of the current song or pause state at once.
    // Per guest, since each sees whether they voted to skip; the tally also changes with guests and the host's settings.
    playback?.let { manager ->
        launch {
            combine(manager.state, manager.skipVoters, sessionManager.session, manager.settings.skipVoteEnabled, manager.settings.skipVotePercent) { _, _, _, _, _ -> }
                .collect { hub.broadcastPerGuest { token -> nowPlayingJson(manager, sessionManager, token) } }
        }
    }

    // The host's theme reaches every guest phone at once.
    settings?.let { s -> launch { s.currentTheme.collect { hub.broadcast(themeJson(it)) } } }

    routing {
        post("/api/vote") {
            val request = call.receive<VoteRequest>()
            if (!sessionManager.isValidToken(request.token)) return@post call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad_token"))
            if (sessionManager.isMuted(request.token)) return@post call.respond(HttpStatusCode.Forbidden, ErrorResponse("muted"))
            if (queue.vote(request.entryId, request.token, request.vote)) call.respond(HttpStatusCode.NoContent)
            else call.respond(HttpStatusCode.NotFound, ErrorResponse("no_such_song"))
        }

        post("/api/skip") {
            val request = call.receive<SkipRequest>()
            if (!sessionManager.isValidToken(request.token)) return@post call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad_token"))
            if (sessionManager.isMuted(request.token)) return@post call.respond(HttpStatusCode.Forbidden, ErrorResponse("muted"))
            val guests = sessionManager.session.value?.guests?.map { it.token }?.toSet().orEmpty()
            when (playback?.castSkipVote(request.token, request.vote, guests) ?: SkipVoteResult.IDLE) {
                SkipVoteResult.DISABLED -> call.respond(HttpStatusCode.Forbidden, ErrorResponse("skip_vote_disabled"))
                SkipVoteResult.IDLE -> call.respond(HttpStatusCode.NotFound, ErrorResponse("nothing_playing"))
                else -> call.respond(HttpStatusCode.NoContent)
            }
        }

        post("/api/queue") {
            val request = call.receive<AddSongRequest>()
            val guest = sessionManager.guestFor(request.token)
                ?: return@post call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad_token"))
            if (sessionManager.isMuted(guest.token)) return@post call.respond(HttpStatusCode.Forbidden, ErrorResponse("muted"))
            when (queue.add(request.song, guest.token, guest.name)) {
                is AddResult.Added -> call.respond(HttpStatusCode.Created) // guests see it via the queue push
                AddResult.Invalid -> call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_song"))
                AddResult.Duplicate -> call.respond(HttpStatusCode.Conflict, ErrorResponse("duplicate"))
                AddResult.QueueFull -> call.respond(HttpStatusCode.Conflict, ErrorResponse("queue_full"))
                AddResult.Explicit -> call.respond(HttpStatusCode.UnprocessableEntity, ErrorResponse("explicit"))
                AddResult.Locked -> call.respond(HttpStatusCode.Locked, ErrorResponse("queue_locked"))
                AddResult.LimitReached -> call.respond(HttpStatusCode.Conflict, ErrorResponse("limit_reached"))
            }
        }


        post("/api/join") {
            val request = call.receive<JoinRequest>()
            when (val result = sessionManager.join(request.code, request.name, request.deviceId)) {
                is JoinResult.Joined -> call.respond(JoinResponse(result.guest.token, result.guest.name))
                JoinResult.NoSession -> call.respond(HttpStatusCode.Gone, ErrorResponse("no_session"))
                JoinResult.WrongCode -> call.respond(HttpStatusCode.NotFound, ErrorResponse("wrong_code"))
                JoinResult.InvalidName -> call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_name"))
                JoinResult.Full -> call.respond(HttpStatusCode.Conflict, ErrorResponse("full"))
                JoinResult.Locked -> call.respond(HttpStatusCode.Locked, ErrorResponse("room_locked"))
                JoinResult.Kicked -> call.respond(HttpStatusCode.Forbidden, ErrorResponse("kicked"))
            }
        }

        post("/api/link") {
            val request = call.receive<LinkRequest>()
            if (!sessionManager.isValidToken(request.token)) return@post call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad_token"))
            val videoId = YouTubeLinkResolver.videoId(request.url) ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("invalid_link"))
            if (youtube == null) return@post call.respond(HttpStatusCode.ServiceUnavailable, ErrorResponse("youtube_unavailable"))
            val song = try {
                youtube.resolve(videoId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                return@post call.respond(HttpStatusCode.BadGateway, ErrorResponse("youtube_unreachable"))
            }
            when {
                song == null -> call.respond(HttpStatusCode.NotFound, ErrorResponse("unavailable_video"))
                queue.blocks(song) -> call.respond(HttpStatusCode.UnprocessableEntity, ErrorResponse("explicit"))
                else -> call.respond(song)
            }
        }

        get("/api/library") {
            val token = call.request.queryParameters["token"]
            if (token == null || !sessionManager.isValidToken(token)) return@get call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad_token"))
            val offset = call.request.queryParameters["offset"]?.toIntOrNull() ?: 0
            val page = library?.browse(offset, JukeboxConfig.LIBRARY_PAGE_SIZE).orEmpty()
            // The next offset counts the unfiltered page, so hidden songs do not shift paging.
            call.respond(LibraryPage(page.filterNot(queue::blocks), (offset + page.size).takeIf { page.size == JukeboxConfig.LIBRARY_PAGE_SIZE }))
        }

        get("/api/search") {
            val token = call.request.queryParameters["token"]
            if (token == null || !sessionManager.isValidToken(token)) return@get call.respond(HttpStatusCode.Unauthorized, ErrorResponse("bad_token"))
            val result = musicSources.search(call.request.queryParameters["q"].orEmpty())
            call.respond(SearchResponse(result.songs.filterNot(queue::blocks), result.failed))
        }

        webSocket("/ws") {
            val token = call.request.queryParameters["token"]
            if (token == null || !sessionManager.isValidToken(token)) {
                close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "invalid token"))
                return@webSocket
            }
            hub.add(this, token)
            try {
                sessionManager.session.value?.let { send(Frame.Text(Json.encodeToString(SessionUpdate("session", it.guests.size)))) }
                send(Frame.Text(queueJson(queue, playback, token)))
                playback?.let { send(Frame.Text(nowPlayingJson(it, sessionManager, token))) }
                settings?.let { send(Frame.Text(themeJson(it.currentTheme.value))) }
                for (ignored in incoming) Unit // M1 guests only listen; keep the socket open until it closes
            } finally {
                hub.remove(this)
            }
        }

        get("/{path...}") {
            val path = call.parameters.getAll("path").orEmpty().joinToString("/").ifEmpty { "index.html" }
            val bytes = if (".." in path) null else openAsset("guest/$path")?.use { it.readBytes() }
            if (bytes == null) call.respond(HttpStatusCode.NotFound) else call.respondBytes(bytes, ContentType.defaultForFilePath(path))
        }
    }
}

/** The queue as one guest sees it: play order, estimates, scores and that guest's own votes. */
private fun queueJson(queue: QueueManager, playback: PlaybackManager?, token: String): String {
    val state = queue.state.value // one snapshot, so order and scores always match
    val items = PlayTimeEstimate.items(Ordering.order(state), state, token, playback?.state?.value?.remainingAt(System.currentTimeMillis()) ?: 0)
    val quota = FairPlay.quota(items, token, queue.fairPlayLimit)
    return Json { encodeDefaults = true }.encodeToString(QueueUpdate(items, locked = state.locked, myCount = quota.count, limit = quota.limit, slotFreesInMs = quota.slotFreesInMs, mineIsNext = NextUp.isMine(items.map { it.entry }, token)))
}

/** What one guest sees of the current song: whether it plays, the position right now, and the skip tally with their own vote. The host's notice is not sent. */
private fun nowPlayingJson(playback: PlaybackManager, sessionManager: SessionManager, token: String): String {
    val state = playback.state.value
    val guests = sessionManager.session.value?.guests?.map { it.token }?.toSet().orEmpty()
    val voters = playback.skipVoters.value
    return Json { encodeDefaults = true }.encodeToString(
        NowPlayingUpdate(
            state.entry?.song, state.isPlaying, state.positionAt(System.currentTimeMillis()), state.entry?.isAutoplay == true,
            skipEnabled = playback.settings.skipVoteEnabled.value,
            skipVotes = SkipVote.count(voters, guests),
            skipNeeded = SkipVote.needed(guests.size, playback.settings.skipVotePercent.value),
            iVotedSkip = token in voters,
        ),
    )
}

/** The theme message for guests. */
private fun themeJson(theme: ThemeId): String = Json { encodeDefaults = true }.encodeToString(ThemeUpdate(theme.wireId))
