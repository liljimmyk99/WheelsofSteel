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
