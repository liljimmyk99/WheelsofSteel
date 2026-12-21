package com.wheelsofsteel.jukebox.Shared.Service

import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.MediaStore
import com.wheelsofsteel.jukebox.Shared.Model.Song
import com.wheelsofsteel.jukebox.Shared.Model.SongSource

/** Reads songs from the tablet's music library. An interface so [LocalMusicSource] can be unit-tested without a device. */
interface LibraryReader {
    /** Songs whose title, artist or album contains [search] (all songs if null), sorted by title. Empty if access is not granted. */
    fun query(search: String?, offset: Int, limit: Int): List<Song>
}

/** [LibraryReader] backed by MediaStore; needs the Read media audio permission, otherwise it returns nothing. */
class MediaStoreLibraryReader(private val context: Context) : LibraryReader {
    override fun query(search: String?, offset: Int, limit: Int): List<Song> {
        val like = search?.let { LocalMusicSource.likePattern(it) }
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0" +
            if (like == null) "" else " AND (${MediaStore.Audio.Media.TITLE} LIKE ? ESCAPE '\\' OR " +
                "${MediaStore.Audio.Media.ARTIST} LIKE ? ESCAPE '\\' OR ${MediaStore.Audio.Media.ALBUM} LIKE ? ESCAPE '\\')"
        val args = if (like == null) null else arrayOf(like, like, like)
        val queryArgs = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
            args?.let { putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, it) }
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION,
        )
        return try {
            context.contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection, queryArgs, null)?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(Song(SongSource.LOCAL, cursor.getLong(0).toString(), cursor.getString(1).orEmpty(), cursor.getString(2).orEmpty(), cursor.getLong(3)))
                    }
                }
            }.orEmpty()
        } catch (_: SecurityException) {
            emptyList() // permission not granted (yet)
        }
    }
}
