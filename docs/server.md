# Local web server

**What it does:** while a session is active, the tablet runs a small web server on port 8080 (`JukeboxConfig.SERVER_PORT`). Guests' phones open it to get the guest web app, join, and receive live updates.

## Who talks to whom
```
HostHomeViewModel --start()/end()--> SessionManager <--collect-- JukeboxApp
                                                          |  session active? start/stop
                                                          v
                                          JukeboxForegroundService --owns--> JukeboxServer
                                                                                |  uses
                                                                    SessionManager, GuestHub
Guest phone --HTTP/WebSocket--> JukeboxServer
```
- `JukeboxApp` watches `SessionManager.session`. A session starting launches `JukeboxForegroundService` (so the server survives screen lock); the session ending stops it.
- `JukeboxServer` (`Shared/Service`) is Ktor CIO. Routes live in `jukeboxModule` so tests can mount them without a socket.
- `MusicSourceRegistry` (`Shared/Service`) fans a search out to every `MusicSource` (interface in the same folder) and merges results; one failing source is skipped and flagged. Sources are added in later PRs (local files, YouTube); until then it is empty.
- `GuestHub` keeps the open WebSockets and broadcasts to them.

## Endpoints
| Route | Purpose |
| --- | --- |
| `GET /` and `/<file>` | Guest web app from `app/src/main/assets/guest/` (404 for unknown files and any path containing `..`). |
| `POST /api/join` | Body `{code, name, deviceId?}`. 200 `{token, name}`; errors `{error}`: 410 `no_session`, 404 `wrong_code`, 400 `invalid_name`, 409 `full`, 423 `room_locked` (host locked the room), 403 `kicked` (this `deviceId` was kicked). |
| `GET /api/search?q=&token=` | Searches every music source. 200 `{songs:[Song], failed}`; `failed` is true if a source (e.g. YouTube offline) could not be reached. 401 `bad_token` without a valid guest token. |
| `POST /api/queue` | Body `{token, song}`. 201 on success (the new queue arrives by push). 401 `bad_token`; 400 `invalid_song`; 409 `duplicate`, `queue_full` or `limit_reached` (fair-play limit); 403 `muted`; 423 `queue_locked` (host locked the queue). The song data from the guest is validated (title, lengths, duration), not trusted. |
| `POST /api/vote` | Body `{token, entryId, vote}` with vote 1, -1 or 0 (take back). 204; 401 `bad_token`; 403 `muted`; 404 `no_such_song`. |
| `POST /api/link` | Body `{token, url}`: a pasted YouTube link. 200 a `Song`; errors `{error}`: 401 `bad_token`, 400 `invalid_link`, 404 `unavailable_video`, 503 `youtube_unavailable` (no API key), 502 `youtube_unreachable`. |
| `GET /api/library?offset=&token=` | One page (50) of the tablet's songs sorted by title: `{songs, next}`; `next` is the offset for the next page, or null at the end. 401 `bad_token`. |
| `GET /ws?token=` | WebSocket for joined guests. Pushes `{"type":"session","guests":N}` on every session change and `{"type":"queue","items":[...],"locked":bool,"myCount":n,"limit":n,"slotFreesInMs":ms|null}` (the whole queue, whether the host locked it, and this guest's own fair-play info; `limit` 0 = off; tokens are never sent) on every queue change and once on connect and `{"type":"ended"}` (then closes) when the session ends, and `{"type":"kicked"}` (only to the removed guest, then their socket closes) when the host kicks them. The server finds kicked guests by closing every socket whose token is no longer in the session (`GuestHub.kickUnknown`). A bad token is closed with a policy-violation code. |

The 50-guest cap is enforced at join time (`SessionManager`); a socket needs a valid token, so sockets can never exceed it. Pushes are sent straight from the change, well inside the 2 s target.

## Things to know
- If port 8080 is taken the service logs the error and stops; the host screen does not yet show this.
- The foreground notification uses a system icon as a placeholder; `POST_NOTIFICATIONS` is requested at launch, the server runs even if it is refused.
- The session lives in memory only; if Android kills the app the session is gone (`START_NOT_STICKY`).

## Now playing push
`GET /ws` also pushes `{"type":"nowplaying",…}` (see `docs/playback.md`) on connect and on every playback change when the server has a `PlaybackManager`.

## Skip by vote (issue #20)
`POST /api/skip` body `{token, vote}` (true = vote to skip, false = take it back): 204 on success; 401 `bad_token`; 403 `muted` or `skip_vote_disabled`; 404 `nothing_playing`. The now-playing push is now sent per guest and also carries `skipEnabled`, `skipVotes`, `skipNeeded` and `iVotedSkip`; it is re-sent when votes, guests or the host's skip settings change. Tokens are never sent.

## "Your song is next" (issue #21)
The per-guest queue push (`QueueUpdate`) has a `mineIsNext` flag from `NextUp.isMine`. The guest page decides when to show the banner or notification; see `guest-web.md`.
