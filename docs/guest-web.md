# Guest web app

**What it does:** the page guests open (by scanning the QR or typing the tablet's address). They enter the room code and a required display name, join, and then see a live "N people are here" line. No account, no install.

Files live in `app/src/main/assets/guest/` and are served by `JukeboxServer` (see server.md):

| File | Role |
| --- | --- |
| `index.html` | Three views in one page: join form, joined, session ended. Only the active view is visible. |
| `form.js` | Pure helpers (code and name validation, error messages). Tested with Node: `node --test app/src/test/guest/*.test.mjs`. |
| `app.js` | Wires the form: `POST /api/join`, then opens `/ws?token=`. Reconnects after a drop; shows "ended" when the host ends the session; returns to the form if the token is rejected. |
| `app.css` | Modern theme colours, rem sizing (scales with browser text size), 3.25rem inputs and 3.5rem button for touch. |

- `?code=ABCD` (from the QR) prefills the room code and moves focus to the name.
- The token and name are kept in `sessionStorage` so a refresh keeps the guest in; closing the tab forgets them.
- The code alphabet, length (4) and name limit (30) in `form.js` mirror `RoomCodeGenerator` and `JukeboxConfig`; change both together. The server stays the authority and re-validates.
- It is plain ES-module JavaScript with no build step, so no generated files are committed.
