package com.wheelsofsteel.jukebox.Shared.Model

import kotlinx.serialization.Serializable

/** Where a song comes from. The two sources behave differently at playback time (spec: Music sources). */
enum class SongSource { LOCAL, YOUTUBE }

/**
 * One song in either source, in the shape the queue and the guest web app share.
 * [sourceId] is the id inside its source (a MediaStore id or a YouTube video id); [id] is
 * `"<source>:<sourceId>"`, unique across both sources.
 */
@Serializable
data class Song(
    val source: SongSource,
    val sourceId: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val thumbnailUrl: String? = null,
    /** Marked explicit: age-restricted on YouTube, or "(Explicit)" in a local title. Best effort; see [ExplicitFilter]. */
    val explicit: Boolean = false,
) {
    val id: String get() = "${source.name.lowercase()}:$sourceId"
}
