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

`JukeboxApp` creates one `SessionManager`, shared by the UI and (from issue #2) the web server.

## Tunables
`Shared/Model/JukeboxConfig.kt`: server port (8080, a guess), guest cap (50), name length (30).

## Network address and hotspot guidance
- While hosting, the screen shows the QR code and, under it, the short address (`192.168.1.20:8080`) guests can type.
- `NetworkAddressProvider` only accepts a Wi-Fi or Ethernet network (cellular is unreachable for guests). If the tablet is itself the hotspot there is no "active network", so it falls back to the hotspot interface (`ap*`, `wlan*`, `swlan*`, `softap*`) and its private IPv4 address. Vendors name that interface differently, so the prefix list may need extending after device tests.
- With no address, `HostHomeState.needsNetwork` is true and the screen shows `NetworkGuidanceCard` with "Open hotspot settings". Apps cannot turn a hotspot on, so the button opens the system tethering screen (falling back to wireless settings).
- When the host returns from settings, `HostHomeView` calls `HostHomeViewModel.refreshNetwork()` on resume, so the QR appears without restarting the session. The address is read once per start/resume, not live; switching Wi-Fi mid-session needs the host to leave and return to the app.
