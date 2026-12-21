package com.wheelsofsteel.jukebox.Shared.Model

import kotlinx.serialization.Serializable

/** Body of `POST /api/join`. */
@Serializable data class JoinRequest(val code: String, val name: String)

/** Successful join: the guest keeps [token] and uses it to open the WebSocket. */
@Serializable data class JoinResponse(val token: String, val name: String)

/** Error body; [error] is one of `no_session`, `wrong_code`, `invalid_name`, `full`. */
@Serializable data class ErrorResponse(val error: String)

/** Pushed to every connected guest when the session changes. [type] is `session` or `ended`. */
@Serializable data class SessionUpdate(val type: String, val guests: Int = 0)

/** Body of `GET /api/search`: matching [songs] from every source; [failed] is true if a source could not be reached. */
@Serializable data class SearchResponse(val songs: List<Song>, val failed: Boolean = false)
