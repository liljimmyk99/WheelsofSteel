package com.wheelsofsteel.jukebox.Shared.Model

import kotlinx.serialization.Serializable

/** Body of `POST /api/join`. */
@Serializable data class JoinRequest(val code: String, val name: String, val deviceId: String = "")

/** Successful join: the guest keeps [token] and uses it to open the WebSocket. */
@Serializable data class JoinResponse(val token: String, val name: String)

/** Error body; [error] is one of `no_session`, `wrong_code`, `invalid_name`, `full`, `room_locked`, `kicked`, `muted`, `limit_reached`, `skip_vote_disabled`, `nothing_playing`. */
@Serializable data class ErrorResponse(val error: String)

/** Pushed to every connected guest when the session changes. [type] is `session`, `ended`, or `kicked` (sent only to the removed guest, then their socket closes). */
@Serializable data class SessionUpdate(val type: String, val guests: Int = 0)

/** Body of `GET /api/search`: matching [songs] from every source; [failed] is true if a source could not be reached. */
@Serializable data class SearchResponse(val songs: List<Song>, val failed: Boolean = false)

/** Body of `POST /api/queue`: the song a guest wants to add. */
@Serializable data class AddSongRequest(val token: String, val song: Song)

/**
 * Pushed to every guest on each queue change (and once on connect): the whole queue, in play order, and whether the host [locked] it.
 * The last three are this guest's own fair-play info: [myCount] songs queued, the host's [limit] (0 = no limit) and
 * [slotFreesInMs] until their next song starts (null if none queued). [mineIsNext] is true while the song that plays next is theirs.
 */
@Serializable data class QueueUpdate(
    val items: List<QueueItem>,
    val type: String = "queue",
    val locked: Boolean = false,
    val myCount: Int = 0,
    val limit: Int = 0,
    val slotFreesInMs: Long? = null,
    val mineIsNext: Boolean = false,
)

/** Body of `POST /api/vote`: [vote] is 1 (up), -1 (down) or 0 (remove my vote). */
@Serializable data class VoteRequest(val token: String, val entryId: String, val vote: Int)

/** Body of `GET /api/library`: one page of the tablet's songs; [next] is the offset for the next page, or null at the end. */
@Serializable data class LibraryPage(val songs: List<Song>, val next: Int? = null)

/** Body of `POST /api/link`: a YouTube link a guest pasted. */
@Serializable data class LinkRequest(val token: String, val url: String)

/**
 * Pushed to every guest when the song changes or playback pauses/resumes (and once on connect). [song] is null when
 * nothing plays; [autoplay] is true when the jukebox picked it itself. [positionMs] is the position when this was sent; the guest page counts on from there while [isPlaying],
 * so no message is needed every second.
 */
@Serializable data class NowPlayingUpdate(
    val song: Song?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val autoplay: Boolean = false,
    val type: String = "nowplaying",
    val skipEnabled: Boolean = false,
    val skipVotes: Int = 0,
    val skipNeeded: Int = 0,
    val iVotedSkip: Boolean = false,
)

/** Body of `POST /api/skip`: [vote] true to vote to skip the current song, false to take the vote back. */
@Serializable data class SkipRequest(val token: String, val vote: Boolean)

/** Pushed to every guest on connect and whenever the host picks another theme; [theme] is a `ThemeId.wireId`. */
@Serializable data class ThemeUpdate(val theme: String, val type: String = "theme")
