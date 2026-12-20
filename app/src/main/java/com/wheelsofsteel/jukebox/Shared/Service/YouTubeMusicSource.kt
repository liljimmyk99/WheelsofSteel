package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The daily YouTube quota is used up, so no more searches today. */
class QuotaExceededException : Exception("YouTube search quota used up for today")

/**
 * Searches regular YouTube through the Data API (`search.list`, then `videos.list` for lengths).
 * Only embeddable videos are returned, because they play in the official embedded player (spec: hard rules).
 * Nothing from YouTube is stored or cached. [get] fetches a URL and returns the body; it is a parameter so tests need no network.
 */
class YouTubeMusicSource(
    private val apiKey: String,
    private val quota: QuotaGuard = QuotaGuard(JukeboxConfig.YOUTUBE_DAILY_QUOTA),
    private val get: (String) -> String = ::httpGet,
) : MusicSource {
    override suspend fun search(query: String): List<Song> {
        if (query.length < JukeboxConfig.YOUTUBE_MIN_QUERY) return emptyList()
        if (!quota.tryCharge(SEARCH_COST + LOOKUP_COST)) throw QuotaExceededException()
        return withContext(Dispatchers.IO) {
            val searchUrl = "$API/search?part=snippet&type=video&videoEmbeddable=true&maxResults=${JukeboxConfig.SEARCH_LIMIT}" +
                (JukeboxConfig.YOUTUBE_MUSIC_CATEGORY?.let { "&videoCategoryId=$it" } ?: "") + "&q=${encode(query)}&key=${encode(apiKey)}"
            val found = parseSearch(get(searchUrl))
            if (found.isEmpty()) return@withContext emptyList()
            val lengths = parseDurations(get("$API/videos?part=contentDetails&id=${found.joinToString(",") { it.sourceId }}&key=${encode(apiKey)}"))
            // Live streams and anything without a length cannot be queued sensibly, so they are dropped.
            found.mapNotNull { song -> lengths[song.sourceId]?.takeIf { it > 0 }?.let { song.copy(durationMs = it) } }
        }
    }

    companion object {
        private const val API = "https://www.googleapis.com/youtube/v3"
        private const val SEARCH_COST = 100
        private const val LOOKUP_COST = 1

        private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")

        /** Reads `search.list` JSON into songs with a zero length (filled in from `videos.list`). */
        fun parseSearch(json: String): List<Song> =
            Json.parseToJsonElement(json).jsonObject["items"]?.jsonArray.orEmpty().mapNotNull { item ->
                val videoId = item.jsonObject["id"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val snippet = item.jsonObject["snippet"]?.jsonObject ?: return@mapNotNull null
                Song(
                    SongSource.YOUTUBE, videoId,
                    decodeEntities(snippet.text("title")), decodeEntities(snippet.text("channelTitle")), 0,
                    snippet["thumbnails"]?.jsonObject?.get("default")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull,
                )
            }

        /** Reads `videos.list` JSON into video id -> length in ms (ISO 8601 such as `PT3M25S`). */
        fun parseDurations(json: String): Map<String, Long> =
            Json.parseToJsonElement(json).jsonObject["items"]?.jsonArray.orEmpty().mapNotNull { item ->
                val id = item.jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val iso = item.jsonObject["contentDetails"]?.jsonObject?.get("duration")?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                runCatching { Duration.parse(iso).toMillis() }.getOrNull()?.let { id to it }
            }.toMap()

        /** The API sends titles with HTML entities (`&amp;`, `&#39;`); turn them back into characters. */
        fun decodeEntities(text: String): String =
            text.replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }
                .replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")

        private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()

        private fun httpGet(url: String): String {
            val connection = URI(url).toURL().openConnection() as HttpURLConnection
            connection.connectTimeout = 3000
            connection.readTimeout = 3000
            return try {
                check(connection.responseCode == 200) { "YouTube answered ${connection.responseCode}" }
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
