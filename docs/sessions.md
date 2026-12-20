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
