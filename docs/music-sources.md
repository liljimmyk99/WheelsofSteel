# Music sources

**What it does:** one queue holds songs from two places, the host tablet's files and YouTube. Both are reduced to the same `Song` (`Shared/Model/Song.kt`): source, source id, title, artist, duration, optional thumbnail. `Song.id` (`local:123`, `youtube:abc`) is unique across both.

- `MusicSource` (`Shared/Service`): `suspend fun search(query): List<Song>`. Implementations: local files (below) and YouTube (below).
- `MusicSourceRegistry`: calls every source, concatenates results, drops duplicate ids, and returns `SearchResult(songs, failed)`. A source that throws is skipped so the other still answers (YouTube offline must not break local search). Cancellation is not swallowed.
- `JukeboxServer` exposes it as `GET /api/search` (see server.md); guests need their token.

## Host tablet files
- `LocalMusicSource` (a `BrowsableSource`: search plus paged browse) reads through a `LibraryReader`. `MediaStoreLibraryReader` is the real one (MediaStore, music only, title/artist/album `LIKE` search with the guest's `%` and `_` escaped); tests use a fake, so no device is needed for the logic.
- Needs `READ_MEDIA_AUDIO` (Android 16 only; no legacy storage permission). `MainActivity` asks on launch together with notifications. If the host says no, MediaStore throws `SecurityException`, which is caught: the library just looks empty, and the guest page tells guests the host may need to allow music access. The host screen does not show a warning yet.
- Songs are identified by their MediaStore id (`local:<id>`). Playing them is described in `docs/playback.md`.
- Guests: the "Browse the tablet's music" button on the guest page pages through `GET /api/library`; search results include local songs too.

## YouTube (pasted links only)
- **No YouTube search.** Guests paste a YouTube link into the search box; the guest page sends it to `POST /api/link` and lists the video as a result with an Add button.
- `YouTubeLinkResolver` (`Shared/Service`) pulls the video id out of watch, youtu.be, shorts, embed and live links (only youtube.com, m., music. and youtu.be hosts; anything else is `invalid_link`), then asks the Data API about that one video (`videos.list`, 1 quota unit) for title, channel and length. Videos that cannot play in the official embedded player, and live streams, are refused (`unavailable_video`). Uses plain `HttpURLConnection`, no new dependency. Nothing from YouTube is stored or cached beyond the in-memory queue of the session.
- **Key:** `youtube.api.key=...` in `local.properties` (git-ignored) or the `YOUTUBE_API_KEY` env var in CI, read in `app/build.gradle.kts` into `BuildConfig.YOUTUBE_API_KEY`. Without a key `/api/link` answers `youtube_unavailable` and local music still works. The host's "Add a song" dialog (see `queue.md`) uses the same resolver and says when links are not set up.
- **Offline:** a network error answers `youtube_unreachable` (502); local search and the queue keep working.
- `GET /api/search` now searches only the tablet's own files.
