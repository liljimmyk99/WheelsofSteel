# Playback

**What it does:** plays the queue, one song at a time, and keeps the estimated play times honest.

## Who does what
- `PlaybackManager` (`Shared/Service`) is the single source of truth: `state` is a `NowPlaying` (current `QueueEntry`, playing or paused, position, optional host notice). It plays nothing itself. `advance()` takes the head of the queue (`QueueManager.popNext()`), and is also what "skip" and "song ended" call. `fail(notice)` skips a broken song and keeps a message for the host.
- Position is stored as "`positionMs` at `updatedAt`", so screens and guests work out the live position themselves (`NowPlaying.positionAt`); nobody has to be pushed an update every second.
- `PlaybackService` (`Shared/Service`) is a Media3 `MediaSessionService` that plays **local** songs from MediaStore and follows the manager. Its media session provides the notification and lock-screen controls. It holds the current song plus the next local song already loaded, so changes are gapless. It reports pause/resume, seeks, transitions and errors back to the manager. YouTube songs are not played here (see the YouTube player, issue #12).
- `JukeboxApp` creates the manager and starts/stops `PlaybackService` together with the server service while a session is active.
- `PlayTimeEstimate` adds the time left in the current song to every queue estimate; `JukeboxServer` resends the queue when the song or pause state changes so guests' estimates follow.

## Not covered by unit tests
Lock-screen controls, Doze survival and the <1 s gap need a device. The Notification's "next" button only exists while the next song is local and already loaded.

## Now playing screen (`NowPlaying/`)
- `NowPlayingViewModel` combines `PlaybackManager.state` and the queue with a one-second tick into `NowPlayingState` (title, artist, progress, next 3 songs, host notice). The mapping is the pure `NowPlayingState.from`, unit tested.
- `NowPlayingView` is shown inside `HostHomeView` above the queue. Components (`NowPlaying/View/components`): `AlbumArtView` (MediaStore thumbnail for local songs, a letter tile otherwise), `ProgressBarView`, `UpNextView`. The room code stays in `HostHomeView` (it is already large at the top of the same screen), so it is not repeated.
- A skipped-song notice from `PlaybackManager.fail` shows above the player with a Dismiss button.

## YouTube player (`YouTubePlayerView`)
YouTube songs play in the official IFrame player inside a WebView, shown by `NowPlayingView` in place of the album art. `PlaybackService` ignores them.

How it follows the rules (SPEC: Music sources, AGENTS: hard rules):
- **On screen, at least 200 x 200 dp (16:9, full width), nothing drawn over it.** Title, progress and the queue are in the column below it.
- **No background play:** `NowPlayingView` calls `PlaybackManager.pauseIfYouTube()` on `ON_STOP` (host left the app). The screen is kept awake while hosting (`HostHomeView.KeepScreenOn`).
- **No audio-only, no downloads, no caching:** only the embedded player is used, loaded with `LOAD_NO_CACHE`; navigation away from the player page is blocked.
- **Offline:** the song is skipped with a notice (`PlaybackManager.fail`) when there is no validated network at start, when the connection is lost, or when the player is not ready after 15 s. Local songs and the queue are unaffected.
- The video id is checked against the 11-character YouTube format before it is put in the page, because a guest's request supplies it.
- The player reports play/pause (with position), end and errors through a small JavaScript bridge into `NowPlayingViewModel`, which updates `PlaybackManager`. A video that cannot be embedded raises an error and is skipped.

Not covered by unit tests (needs a device): rendering, autoplay in the WebView, the 15 s timeout and the offline skip.

## Guests see what plays (`nowplaying` push)
- `JukeboxServer` sends `NowPlayingUpdate` (`{"type":"nowplaying","song":…|null,"isPlaying":…,"positionMs":…}`) to every guest each time `PlaybackManager.state` changes (song change, pause, resume, seek) and once when a guest connects. The host's notice is never sent.
- `positionMs` is the position when the message was sent. The guest page (`nowplaying.js`, tested in `app/src/test/guest/nowplaying.test.mjs`) counts on from the moment it arrived while the song is playing, so there is no per-second traffic and no clock sync between phone and tablet.
- The card sits above the search box in `index.html`; its title is an `aria-live` region and the bar has a label.

## Autoplay (queue empty)
- `PlaybackManager.autoplayIfIdle(source)` gets a song from an `AutoplaySource` while the host has autoplay on (`HostSettings.autoplayEnabled`). If nothing is playing and the queue is empty it plays at once; otherwise it waits as the next pick. A queued song always goes first.
- **Picked ahead:** when a song ends, is skipped or fails with an empty queue, `advance()` goes straight to the waiting pick. It used to go idle first, so the now playing screen flashed "Nothing playing" and jumped at every autoplay change.
- **Stops after repeated failures:** after `JukeboxConfig.AUTOPLAY_MAX_FAILURES` songs in a row fail to play (**[Guess]** 3) autoplay stops and the notice stays on screen, instead of flickering through an unplayable library. Autoplay works again after someone queues a song. A song that ends normally or is skipped resets the count.
- `ShuffleLibraryAutoplay` (`Shared/Service/AutoplaySource.kt`) reads the tablet's library once (up to `JukeboxConfig.AUTOPLAY_POOL_MAX` songs), plays it in random order, reshuffles when it runs out and avoids a back-to-back repeat. Local files only, so it works offline. **[Guess]** the host picking a specific playlist is a later addition; `AutoplaySource` is the place to plug it in.
- `PlaybackService` re-checks on every playback, queue or setting change. An autoplayed song is a `QueueEntry` whose id starts with `autoplay-` (`isAutoplay`), shown to guests as "Autoplay". A song a guest queues plays after the current autoplay song.
- The host switch lives in `HostSettings/` (`HostSettingsView`, `HostSettingsViewModel`), default on (`JukeboxConfig.AUTOPLAY_DEFAULT`, **[Guess]**). Settings are in memory and reset when the app restarts.
- Not measured on a device: the first autoplay after a session starts reads the library, so the <2 s target depends on library size (a few thousand songs page in well under a second in principle).

## Explicit filter
- Host switch "Block explicit songs" (`HostSettings.explicitFilterEnabled`, default off, **[Guess]** `JukeboxConfig.EXPLICIT_FILTER_DEFAULT`). Turning it on also removes explicit songs already queued (`QueueManager.removeBlocked`).
- **Best effort, and the switch says so.** `Song.explicit` is set for YouTube videos the Data API reports as age-restricted (`contentDetails.contentRating.ytRating == ytAgeRestricted`, read in `YouTubeLinkResolver.parse`), and for local songs whose title has a bracketed "Explicit" tag (`ExplicitFilter.titleLooksExplicit`; "(Clean)" and "(Non-Explicit)" are not blocked). Android's music library has no explicit flag, so other local songs cannot be detected.
- `QueueManager.blocks(song)` is the one check. It is used by `add` (new `AddResult.Explicit` → HTTP 422 `explicit`), `POST /api/link` (refused when pasted), `GET /api/search` and `GET /api/library` (hidden; the library's next-page offset still counts hidden songs), and autoplay (`ShuffleLibraryAutoplay(allowed = …)`).
- A guest who crafts a request by hand could send a song with `explicit=false` for a YouTube video; the server does not re-check YouTube on add (same trust level as title and length today).

## Hardening notes
- A song's id comes from a guest's request, so playback checks it where it is used: a local song needs a numeric MediaStore id, a YouTube song an 11-character id; otherwise it is skipped with a notice. Song lengths must be above 0.
- `PlaybackManager.fail(entryId, notice)` only acts if that song is still the current one, so late or duplicate failure reports cannot skip the next song.
- `PlaybackService` re-syncs the player on queue changes too, so the preloaded "next" song always matches the queue. Only this app and system controllers (notification, lock screen) may control the media session.
- **Keeping the next song loaded** (`PlayerPlaylist`, `Shared/Model`, unit-tested in `PlayerPlaylistTest`): after a gapless change the finished song is still in front of the playing one in the player's list, so it is removed first; then exactly one item (the next local song, or none) is kept after the playing one. Before issue #74 the playing song could be removed here.
- **Order of events** (issue #74): the service's collectors run on `Dispatchers.Main`, not `Main.immediate`, so they never run halfway through `PlaybackManager.advance` (queue popped, now playing not yet updated). And `onMediaItemTransition` only moves the queue on for a real move on (`AUTO`: the song ended, `SEEK`: skip from the notification), never for the app's own list edits (`PLAYLIST_CHANGED`). Either slip used to pop the following song and lose it.
- **Reports name their song** (issue #76): the YouTube player's state and ended reports carry the entry id (`NowPlayingView` adds it, like `youTubeFailed` already did), and `PlaybackManager.youTubeState` / `songEnded` ignore any report for a song that is no longer current. Reports arrive late, so a closing YouTube player used to pause the next song or skip a second time. The local player's ENDED state goes through the same `songEnded(currentMediaItem id)`: emptying the player when a YouTube song starts also ends it, with no item, and used to pop the YouTube song.
- **Why did it pause?** `PlaybackService.onPlayWhenReadyChanged` logs every pause of the local player to logcat (tag `JukeboxPlayback`) with the Media3 reason: 1 tap or controller, 2 audio focus lost (another app took the audio), 3 headphones or speaker disconnected, 4 remote, 5 end of item. Nothing is collected or sent; it is only for reading with `adb logcat -s JukeboxPlayback`.

## Host controls (issue #17)
`PlaybackControlsView` (`NowPlaying/View/components`) shows Pause/Resume and Skip under the progress bar. `NowPlayingViewModel.togglePlay` calls `PlaybackManager.setPlaying`; `skip` calls `PlaybackManager.skip()` (= `advance()`), which updates the state at once. The players and guests follow the state, so a skip does not wait on any network call. Not unit-tested: how fast Media3 and the YouTube view react on a device.

## Skip by vote (issue #20)
- Host switch "Skip by vote" plus a minus/plus share in 10% steps (`HostSettings.skipVoteEnabled`, `skipVotePercent`; `HostSettingsView` > `StepperRowView`, shared with the fair-play number). **[Guess]** defaults in `JukeboxConfig`: off, 50%, range 10..100.
- `PlaybackManager.castSkipVote(token, vote, guestTokens)` records or withdraws a guest's vote for the current song and calls `advance()` when the pure `SkipVote.reached` says enough guests voted. Votes needed = share of current guests rounded up, at least 1; votes from guests who are no longer in the session do not count; with no guests nothing skips. It returns `SkipVoteResult` (`DISABLED`, `IDLE`, `RECORDED`, `SKIPPED`).
- `skipVoters` is cleared on every song change (`replace`), so votes never carry to the next song. Limitation: if a guest leaves, a skip is only re-checked at the next vote, not on its own.
