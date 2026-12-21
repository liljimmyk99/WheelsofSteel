# Guest web app

**What it does:** the page guests open (by scanning the QR or typing the tablet's address). They enter the room code and a required display name, join, and then see a live "N people are here" line. No account, no install.

Files live in `app/src/main/assets/guest/` and are served by `JukeboxServer` (see server.md):

| File | Role |
| --- | --- |
| `index.html` | Three views in one page: join form, joined, session ended. Only the active view is visible. |
| `form.js` | Pure helpers (code and name validation, error messages). Tested with Node: `node --test app/src/test/guest/*.test.mjs`. |
| `queue.js` | Pure helpers for the queue list: ordinals, wait text, the position/time label and its cycle, durations, add-error messages. Tested in `app/src/test/guest/queue.test.mjs`. |
| `app.js` | Wires the form: `POST /api/join`, then opens `/ws?token=`. Reconnects after a drop; shows "ended" when the host ends the session; returns to the form if the token is rejected. |
| `app.css` | Modern theme colours, rem sizing (scales with browser text size), 3.25rem inputs and 3.5rem button for touch. |

- `?code=ABCD` (from the QR) prefills the room code and moves focus to the name.
- The token and name are kept in `sessionStorage` so a refresh keeps the guest in; closing the tab forgets them.
- The code alphabet, length (4) and name limit (30) in `form.js` mirror `RoomCodeGenerator` and `JukeboxConfig`; change both together. The server stays the authority and re-validates.
- It is plain ES-module JavaScript with no build step, so no generated files are committed.

## Search and queue (M2)
- The joined view has a search box (results 250 ms after the last key; a slow older response is ignored), each result with an **Add** button, and the live queue below.
- Each queue row shows title, artist, length and who added it. The label button on each row cycles between position ("3rd in line") and estimate ("Plays in about 8 min"); the first row always says "Up next".
- The queue arrives as `{type:"queue"}` pushes; guests never poll. See queue.md.
- Each row has up and down arrows (`aria-pressed` shows your vote) and the net score. Tapping your current vote again removes it (`voteAfterTap` in `queue.js`). The queue push carries each guest's own vote, so a refresh keeps it.
- "Browse the tablet's music" shows the library 50 songs at a time ("Show more"); pressing it again closes the list. Browse and search rows are the same `songRow` with an Add button.
- If the search box holds a web link it is looked up as a YouTube video (`/api/link`) instead of searched (`looksLikeLink` in `queue.js`).

## Locked queue (issue #17)
The queue push carries `locked`. While true, the guest page shows a note and disables every **Add** button (`button.add`); voting keeps working. If an add still arrives (423 `queue_locked`), `addErrorMessage` explains it.

## Kicked, muted and locked room (issue #18)
- `deviceId(storage)` in `form.js` creates a random 32-hex id once and keeps it in `localStorage` under `jukebox-device`; it is sent with `POST /api/join`. If storage is blocked it falls back to an id that lasts one page load. Clearing storage or private mode gives a new id, which bypasses a kick.
- Join errors `room_locked` and `kicked` have their own text (`joinErrorMessage`). A `{"type":"kicked"}` WebSocket message shows the "removed from this session" view and stops reconnecting.
- 403 `muted` on adding or voting shows the message from `addErrorMessage`.

## Fair-play limit (issue #19)
The queue push's `myCount`, `limit` and `slotFreesInMs` feed `quotaLabel` / `atLimit` in `queue.js`. `#quota-note` shows "2 of 3 songs queued." and, at the limit, "A slot frees in about N min." (`formatWait`). At the limit every **Add** button is disabled; a 409 `limit_reached` is explained by `addErrorMessage`.

## Skip by vote (issue #20)
`#skip` on the now playing card is shown only while a song plays and `skipEnabled` is true. `skipLabel` (`nowplaying.js`) gives "Vote to skip (2 of 4)" or, after voting, "Take back skip vote (2 of 4)". A tap posts `/api/skip`; the new tally arrives by push, and errors go through `skipErrorMessage` into `#search-note`.

## "Your song is next" notice (issue #21, [Guess])
Optional (spec story 10 is a [Guess]). The queue push's `mineIsNext` goes through `createNextWatcher` (`notify.js`), which fires only when it flips false to true, never on the first push. Then `#next-banner` (`role="status"`, no focus change) shows "Your song is next: title" and hides again when it stops being true. A browser `Notification` is added only if the guest ticked **Notify me when my song is next** (`#notify-next`, off by default, saved in localStorage with a safe fallback) and permission is `granted`. Permission is requested only when the guest ticks the box. Set `NEXT_NOTIFICATIONS_ENABLED` in `notify.js` to false to remove the whole feature.
