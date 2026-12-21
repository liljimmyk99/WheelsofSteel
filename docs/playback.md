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
- YouTube songs have no video slot yet; the YouTube player (issue #12) fills it.
