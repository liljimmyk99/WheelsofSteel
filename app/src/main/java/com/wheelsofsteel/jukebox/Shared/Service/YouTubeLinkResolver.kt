package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Turns a YouTube link a guest pasted into a [Song]. There is no YouTube search: guests bring the link.
 * It asks the Data API about that one video (1 quota unit) for its title and length, and accepts only
 * videos that may play in the official embedded player. Nothing is stored. [get] fetches a URL; it is a parameter so tests need no network.
 */
class YouTubeLinkResolver(private val apiKey: String, private val get: (String) -> String = ::httpGet) {
    /** The song for [videoId], or null if it does not exist, cannot be embedded, or is a live stream. Throws if YouTube is unreachable. */
    suspend fun resolve(videoId: String): Song? = withContext(Dispatchers.IO) {
        val url = "$API/videos?part=snippet,contentDetails,status&id=$videoId&key=${URLEncoder.encode(apiKey, "UTF-8")}"
        parse(get(url))
    }

    companion object {
        private const val API = "https://www.googleapis.com/youtube/v3"
        private val HOSTS = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be", "www.youtu.be")
        private val ID = Regex("[A-Za-z0-9_-]{11}")

        /** The 11-character video id in a YouTube link (watch, youtu.be, shorts, embed, live), or null for anything else. */
        fun videoId(link: String): String? {
            val uri = runCatching { URI(link.trim()) }.getOrNull() ?: return null
            if (uri.scheme != "https" && uri.scheme != "http") return null
            val host = uri.host?.lowercase() ?: return null
            if (host !in HOSTS) return null
            val segments = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
            val candidate = when {
                host.endsWith("youtu.be") -> segments.firstOrNull()
                segments.firstOrNull() in setOf("shorts", "embed", "live") -> segments.getOrNull(1)
                else -> uri.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
            }
            return candidate?.takeIf { ID.matches(it) }
        }

        /** Reads `videos.list` JSON into a song, or null when it is missing, not embeddable or has no length. */
        fun parse(json: String): Song? {
            val item = Json.parseToJsonElement(json).jsonObject["items"]?.jsonArray?.firstOrNull()?.jsonObject ?: return null
            if (item["status"]?.jsonObject?.get("embeddable")?.jsonPrimitive?.booleanOrNull != true) return null
            val snippet = item["snippet"]?.jsonObject ?: return null
            val iso = item["contentDetails"]?.jsonObject?.get("duration")?.jsonPrimitive?.contentOrNull ?: return null
            val length = runCatching { Duration.parse(iso).toMillis() }.getOrNull()?.takeIf { it > 0 } ?: return null // 0 = live
            return Song(
                SongSource.YOUTUBE,
                item["id"]?.jsonPrimitive?.contentOrNull ?: return null,
                snippet["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                snippet["channelTitle"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                length,
                snippet["thumbnails"]?.jsonObject?.get("default")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull,
                explicit = item["contentDetails"]?.jsonObject?.get("contentRating")?.jsonObject?.get("ytRating")?.jsonPrimitive?.contentOrNull == "ytAgeRestricted",
            )
        }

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
