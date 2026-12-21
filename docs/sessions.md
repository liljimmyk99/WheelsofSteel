# Sessions and the host screen

**What it does:** the host taps "Start jukebox"; the tablet creates a session with a 4-character room code and shows it with a QR code that opens `http://<tablet-ip>:8080/?code=XXXX`. "End session" invalidates the code.

## Pieces
| Piece | Where | Role |
| --- | --- | --- |
| `SessionManager` | `Shared/Service` | Owns the one running session (`StateFlow<Session?>`), validates joins (code, trimmed name, 50-guest cap), issues guest tokens. Pure Kotlin, unit-tested. |
| `RoomCodeGenerator` | `Shared/Model/RoomCode.kt` | Random 4-char code, no look-alike characters. |
| `NetworkAddressProvider` | `Shared/Service` | Finds the tablet's IPv4 (active network, else a private address, e.g. when it is the hotspot). |
| `JoinUrl`, `QrMatrix` | `Shared/Model` | Builds the join address and turns it into a QR module grid (ZXing `core`). |
| `HostHomeViewModel` | `HostHome/ViewModel` | Exposes `HostHomeState`, starts and ends sessions. |
| `HostHomeView` | `HostHome/View` | Stateless screen; keeps the screen awake while hosting. |
| `HostGuestsViewModel` / `HostGuestsView` | `HostGuests/` | The host's guest list (name, Mute/Unmute, Kick with a confirm dialog). |

`JukeboxApp` creates one `SessionManager`, shared by the UI and (from issue #2) the web server.

## Tunables
`Shared/Model/JukeboxConfig.kt`: server port (8080, a guess), guest cap (50), name length (30).

## Network address and hotspot guidance
- While hosting, the screen shows the QR code and, under it, the short address (`192.168.1.20:8080`) guests can type.
- `NetworkAddressProvider` only accepts a Wi-Fi or Ethernet network (cellular is unreachable for guests). If the tablet is itself the hotspot there is no "active network", so it falls back to the hotspot interface (`ap*`, `wlan*`, `swlan*`, `softap*`) and its private IPv4 address. Vendors name that interface differently, so the prefix list may need extending after device tests.
- With no address, `HostHomeState.needsNetwork` is true and the screen shows `NetworkGuidanceCard` with "Open hotspot settings". Apps cannot turn a hotspot on, so the button opens the system tethering screen (falling back to wireless settings).
- When the host returns from settings, `HostHomeView` calls `HostHomeViewModel.refreshNetwork()` on resume, so the QR appears without restarting the session. The address is read once per start/resume, not live; switching Wi-Fi mid-session needs the host to leave and return to the app.

## Kick, mute and lock the room (issue #18)
- `SessionManager.kick(token)` removes the guest, so their token stops working (401 on every call, WebSocket closed after a `kicked` message), and remembers their `deviceId` in `Session.kickedDeviceIds`. `HostGuestsViewModel.kick` then calls `QueueManager.removeByToken` (see queue.md).
- **Same device is a [Guess]:** the guest page makes a random id once and keeps it in `localStorage`; it is sent with the join. A join with a kicked id gets 403 `kicked`. Clearing site data, private browsing, or another browser gives a new id, so this stops accidents, not a determined guest. A join with no device id can never be matched. The id is kept only in the session (never sent to other guests) and is deleted with it.
- `setMuted(token, bool)` / `isMuted`: a muted guest stays in the session but gets 403 `muted` on `POST /api/queue` and `/api/vote`.
- `setRoomLocked(bool)` (switch "Lock the room" in `HostSettingsView`): new joins get 423 `room_locked`; guests already in are untouched. This is separate from the queue lock (#17). A kicked device gets `kicked` even while the room is locked.
- Mute, kick and lock state lives in `Session`, so a new session starts clean.

## Privacy and retention (issue #28)
- **Audit:** the manifest asks only for network, foreground service, wake lock, notifications and `READ_MEDIA_AUDIO` (the host's own music). No location, contacts or phone permission. Dependencies are Compose, Media3, Ktor, kotlinx.serialization and ZXing `core`; no analytics, crash-reporting or ads SDK. Guests give a display name only (plus the random per-browser device id, kept in the session only).
- **Ending a session wipes it:** `Session` (code, guests with their names, tokens and device ids, mutes, kicks) is dropped by `SessionManager.end()`. `JukeboxApp` then calls `PlaybackManager.stop()` (now-playing and skip votes) and `QueueManager.clear()` (queue, votes, order mode, lock); the server also clears the queue and closes guest sockets. The app does this itself so it does not depend on the server still running.
- **On disk:** only host preferences persist (player background setting and photo in `HostSettings`/`BackgroundImageStore`, plus settings kept in memory). None of it is tied to a session or a guest, so there is nothing to delete after 24 h and no sweep. A killed app loses all session data because it was never written.
- `RetentionPolicy` (`Shared/Model`) holds the 24 h constant and `isExpired(endedAt)` with an injected clock. It is unused until something session-scoped is persisted; then store the end time and sweep at startup in `JukeboxApp`.
