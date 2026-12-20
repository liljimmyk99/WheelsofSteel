# Shared queue

**What it does:** one list of songs from both sources that every guest sees live. The tablet owns it (`QueueManager`, `Shared/Service`); guests only ask to add.

## Who talks to whom
```
Guest page --POST /api/queue--> JukeboxServer --add()--> QueueManager (StateFlow<List<QueueEntry>>)
                                      ^                          |  collect
                                      +---- GuestHub.broadcast <-+  {"type":"queue","items":[...]}
```
- `QueueEntry` (`Shared/Model`): id, `Song`, `addedBy` (display name), `addedAt`. The adding guest's token is kept on the tablet but is `@Transient`, so it is never sent to guests.
- `QueueManager.add` validates the song (guests send the song data, so it is not trusted), rejects duplicates (same `Song.id`) and caps the queue at `JukeboxConfig.MAX_QUEUE_SIZE` (200, a guess). The queue is cleared when the session ends.
- `PlayTimeEstimate.startsInMs`: sum of the durations of the songs ahead. Nothing plays in this milestone, so there is no "rest of the current song" term yet; playback (M3) adds it. The server sends it per row (`startsInMs`) so the guest page does no maths.
- Every change pushes the whole queue (simple, well inside the 2 s target at party size), and a guest gets the current queue when its socket connects.
- `JukeboxApp` owns the `QueueManager` so the host screen can share it later.
