# Music sources

**What it does:** one queue holds songs from two places, the host tablet's files and YouTube. Both are reduced to the same `Song` (`Shared/Model/Song.kt`): source, source id, title, artist, duration, optional thumbnail. `Song.id` (`local:123`, `youtube:abc`) is unique across both.

- `MusicSource` (`Shared/Service`): `suspend fun search(query): List<Song>`. Implementations: local files (below) and YouTube (below).
- `MusicSourceRegistry`: calls every source, concatenates results, drops duplicate ids, and returns `SearchResult(songs, failed)`. A source that throws is skipped so the other still answers (YouTube offline must not break local search). Cancellation is not swallowed.
- `JukeboxServer` exposes it as `GET /api/search` (see server.md); guests need their token.

## Host tablet files
- `LocalMusicSource` (a `BrowsableSource`: search plus paged browse) reads through a `LibraryReader`. `MediaStoreLibraryReader` is the real one (MediaStore, music only, title/artist/album `LIKE` search with the guest's `%` and `_` escaped); tests use a fake, so no device is needed for the logic.
- Needs `READ_MEDIA_AUDIO` (Android 16 only; no legacy storage permission). `MainActivity` asks on launch together with notifications. If the host says no, MediaStore throws `SecurityException`, which is caught: the library just looks empty, and the guest page tells guests the host may need to allow music access. The host screen does not show a warning yet.
- Songs are identified by their MediaStore id (`local:<id>`). Playing them is M3.
- Guests: the "Browse the tablet's music" button on the guest page pages through `GET /api/library`; search results include local songs too.

## YouTube
- `YouTubeMusicSource` calls the Data API with plain `HttpURLConnection` (no new dependency): `search.list` (video, embeddable only, category Music) then one `videos.list` for lengths. Live streams and results without a length are dropped. Titles are un-escaped (`&amp;` etc.). Nothing from YouTube is stored or cached; the app only holds the songs guests queued, in memory, until the session ends.
- **Key:** `youtube.api.key=...` in `local.properties` (git-ignored) or the `YOUTUBE_API_KEY` env var in CI, read in `app/build.gradle.kts` into `BuildConfig.YOUTUBE_API_KEY`. No key means no YouTube source: local music still works. The host screen does not say so yet.
- **Quota:** a search costs 100 units and the lookup 1; the default daily quota of 10,000 allows about 99 searches. `QuotaGuard` counts units per day and refuses to go over `JukeboxConfig.YOUTUBE_DAILY_QUOTA`; the registry then flags the search as failed (guests see "Some songs couldn't be searched right now") and local results still show. Queries under 3 characters are not sent. Search-as-you-type from many guests can burn the budget fast; if that happens, ask Google for more quota or change the guest page to search YouTube on Enter.
- **Offline:** a network error is just a failed source; local search and the queue keep working.
- Tuning knobs in `JukeboxConfig`: `YOUTUBE_MIN_QUERY`, `YOUTUBE_DAILY_QUOTA`, `YOUTUBE_MUSIC_CATEGORY` (all [Guess]).
