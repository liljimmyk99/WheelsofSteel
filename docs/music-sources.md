# Music sources

**What it does:** one queue holds songs from two places, the host tablet's files and YouTube. Both are reduced to the same `Song` (`Shared/Model/Song.kt`): source, source id, title, artist, duration, optional thumbnail. `Song.id` (`local:123`, `youtube:abc`) is unique across both.

- `MusicSource` (`Shared/Service`): `suspend fun search(query): List<Song>`. Implementations: local files (below) and YouTube (issue #8, not yet written).
- `MusicSourceRegistry`: calls every source, concatenates results, drops duplicate ids, and returns `SearchResult(songs, failed)`. A source that throws is skipped so the other still answers (YouTube offline must not break local search). Cancellation is not swallowed.
- `JukeboxServer` exposes it as `GET /api/search` (see server.md); guests need their token.

## Host tablet files
- `LocalMusicSource` (a `BrowsableSource`: search plus paged browse) reads through a `LibraryReader`. `MediaStoreLibraryReader` is the real one (MediaStore, music only, title/artist/album `LIKE` search with the guest's `%` and `_` escaped); tests use a fake, so no device is needed for the logic.
- Needs `READ_MEDIA_AUDIO` (Android 16 only; no legacy storage permission). `MainActivity` asks on launch together with notifications. If the host says no, MediaStore throws `SecurityException`, which is caught: the library just looks empty, and the guest page tells guests the host may need to allow music access. The host screen does not show a warning yet.
- Songs are identified by their MediaStore id (`local:<id>`). Playing them is M3.
- Guests: the "Browse the tablet's music" button on the guest page pages through `GET /api/library`; search results include local songs too.
