package com.wheelsofsteel.jukebox.Shared.Model

/** Estimated play times for a queue. */
object PlayTimeEstimate {
    /**
     * Milliseconds from now until each entry starts: the sum of the durations of the songs ahead of it.
     * Nothing plays yet in M2, so there is no "remaining time of the current song" term; playback (M3) adds it.
     */
    fun startsInMs(entries: List<QueueEntry>): List<Long> =
        entries.runningFold(0L) { total, entry -> total + entry.song.durationMs }.dropLast(1)

    /** Pairs every entry with its estimate, ready to send to guests. */
    fun items(entries: List<QueueEntry>): List<QueueItem> =
        entries.zip(startsInMs(entries)) { entry, wait -> QueueItem(entry, wait) }
}
