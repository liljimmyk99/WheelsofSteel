# Load check (issue #26)

`scripts/load/load.mjs` holds N guests (default 50) on `/ws` while they add songs, and measures how long a queue
change takes to reach every other guest.

```bash
adb forward tcp:8080 tcp:8080
node scripts/load/load.mjs <roomCode> localhost:8080 50 300   # code, host, guests, seconds (Node 22+)
```

Start a fresh session first: a room that already holds 50 guests answers `full` (that cap works as designed).

## Result: 5 minutes, 50 guests (Small_Tablet emulator, API 36+, debug build)

| Measure | Result |
| --- | --- |
| Guests joined | 50 / 50 |
| Dropped sockets / sockets alive at end | 0 / 50 |
| Songs added (accepted / rejected) | 353 / 0 |
| Queue frames received by all guests | 114,697 |
| Sync latency, add -> seen by all other guests (162 probes) | p50 15 ms, p95 25 ms, max 41 ms (target: 2 s) |
| Crashes / ANRs in logcat | 0 |

A second 60 s run on a fresh session gave p95 31 ms, no drops, no crashes.

## What this does not show
- **Not the 4 h soak or battery test** (the rest of #26): needs a real tablet, screen off.
- **Votes are not exercised.** The generated songs are fake local files, so the host skips them at once and the queue
  is nearly empty; the script's vote branch finds nothing to vote on (it reports `votes: 0`). Use real songs to test voting.
- Emulator on a Mac over `adb forward`, not 50 phones on real Wi-Fi. Latency on a busy router will be higher.
- Playback gaps were not measured.
