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
- Pushes are built per guest (`GuestHub.broadcastPerGuest`) because each guest also gets their own vote (`myVote`). Tokens are never in the payload.
- `JukeboxApp` owns the `QueueManager`, so the host screen and the server share one queue.

## Voting and order
- `QueueState` (`Shared/Model/Ordering.kt`) = base order of entries + votes (entry id -> guest token -> +1/-1) + `OrderMode`. `Ordering.order` is the one place the play order is decided; it is pure and unit-tested (`OrderingTest`).
- **First come** (default): the base order. **By votes**: net score high to low, ties by time added.
- One vote per guest per song; `QueueManager.vote` replaces the old vote, `0` removes it. Removing a song drops its votes.
- **Host drag** (`QueueManager.move`): the order shown becomes the base order and the mode flips back to first come, so the next vote does not undo the drag. (This is our reading of "drag at any time"; the host can switch by-votes on again, which re-sorts.)

## Host screen (`HostQueue/`)
`HostQueueViewModel` (state from `QueueManager.state`) -> `HostQueueView` -> `QueueRowView`. It sits under the guest count on the host home screen. Rows reorder by dragging the handle or with the up/down buttons (the buttons exist because dragging alone fails WCAG 2.5.7). The switch turns by-votes ordering on and off.

## Host controls (issue #17)
- **Remove** (`QueueManager.remove`) and **Play next** (`QueueManager.pinToNext`, same as `move(id, 0)`, so the mode returns to first come) are text buttons under each row in `QueueRowView`; `HostQueueViewModel.remove/pinToNext` call them. Every change is pushed to guests like any other queue change.
- **Lock** (`QueueState.locked`, `QueueManager.setLocked`): while locked, `add` returns `AddResult.Locked` and the server answers 423 `queue_locked`. Voting, removing and reordering still work. The flag rides in the queue push (`locked`), so guests see it at once, and `clear()` resets it. The host switch is in `HostSettingsView` (`HostSettingsViewModel.setQueueLocked`).

## Removing a kicked guest's songs (issue #18)
`QueueManager.removeByToken(token)` drops every entry the guest added (and those entries' votes) and also the votes they cast on other songs, so a removed guest no longer moves the order. The change goes out as a normal queue push.

## Fair-play limit (issue #19)
- Host switch "Limit songs per guest" plus a minus/plus number (`HostSettings.fairPlayEnabled`, `maxSongsPerGuest`; `HostSettingsView` > `StepperRowView`). **[Guess]** defaults in `JukeboxConfig`: off (`FAIR_PLAY_ENABLED_DEFAULT`), 3 songs (`FAIR_PLAY_DEFAULT_LIMIT`), range 1..10.
- `QueueManager.add` returns `AddResult.LimitReached` (server 409 `limit_reached`) when the guest already has `limit` entries queued. Counting is in the pure `FairPlay` model (by guest token; autoplay entries never count). Turning the limit on or down never removes songs already queued; the guest just cannot add until under the limit.
- The song that is playing has already left the queue, so it does not count: a slot frees the moment a guest's next song starts. `FairPlay.slotFreesInMs` is therefore the estimated start of the guest's first queued entry (`PlayTimeEstimate`).
- Each guest's queue push carries `myCount`, `limit`, `slotFreesInMs`; changing the setting re-pushes (`QueueManager.fairPlayLimitChanges`).

## "Your song is next" (issue #21, [Guess])
`NextUp.isMine(entries, token)` (`Shared/Model/NextUp.kt`) is true when the first entry in play order, the song after the current one, was added by that guest. Autoplay entries and blank tokens never match. `queueJson` puts the result in each guest's `mineIsNext`; tokens are never sent.

## Host adds songs (issue #72)
The host can add songs from the tablet, the same two ways guests can: search the tablet library, or paste a YouTube link.
```
HostQueueView "Add a song" button -> AddSongDialog (HostQueue/View/components/AddSongDialog)
   search(query) --> HostQueueViewModel --> MusicSourceRegistry.search (explicit songs hidden via QueueManager.blocks)
   addLink(url)  --> HostQueueViewModel --> YouTubeLinkResolver.videoId / resolve
   add(song)     --> HostQueueViewModel --> QueueManager.add(song, "", JukeboxConfig.HOST_NAME, byHost = true)
                                                 |
                                                 +--> normal queue push to every guest
```
- `byHost = true` skips the queue lock and the fair-play limit (those exist to hold guests back). The explicit filter, duplicate check and `MAX_QUEUE_SIZE` still apply. Unit-tested in `QueueTest.hostAddSkipsLockAndFairPlayButNotOtherChecks`.
- Host entries carry a blank token, which `FairPlay`, `NextUp` and kicking already ignore. They show `JukeboxConfig.HOST_NAME` (**[Guess]** "Host") as the adder.
- The dialog's results, busy state and result message live in `HostAddSongState`, exposed as `HostQueueViewModel.addSong`; the message is a live region so TalkBack reads it. Closing the dialog calls `resetAddSong()`.
- The YouTube checks are the same as the guest `/api/link` route: no API key in the build, no internet, or a video that can't play embedded each show their own message.
