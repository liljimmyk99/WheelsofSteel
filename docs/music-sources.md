# Music sources

**What it does:** one queue holds songs from two places, the host tablet's files and YouTube. Both are reduced to the same `Song` (`Shared/Model/Song.kt`): source, source id, title, artist, duration, optional thumbnail. `Song.id` (`local:123`, `youtube:abc`) is unique across both.

- `MusicSource` (`Shared/Service`): `suspend fun search(query): List<Song>`. Implementations: local files (issue #7) and YouTube (issue #8), not yet written.
- `MusicSourceRegistry`: calls every source, concatenates results, drops duplicate ids, and returns `SearchResult(songs, failed)`. A source that throws is skipped so the other still answers (YouTube offline must not break local search). Cancellation is not swallowed.
- `JukeboxServer` exposes it as `GET /api/search` (see server.md); guests need their token.
