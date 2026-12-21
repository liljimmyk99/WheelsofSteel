package com.wheelsofsteel.jukebox.Shared.Model

/** Estimated play times for a queue. */
object PlayTimeEstimate {
    /**
     * Milliseconds from now until each entry starts: what is left of the current song ([currentRemainingMs],
     * 0 when idle) plus the durations of the songs ahead of it.
     */
    fun startsInMs(entries: List<QueueEntry>, currentRemainingMs: Long = 0): List<Long> =
        entries.runningFold(currentRemainingMs) { total, entry -> total + entry.song.durationMs }.dropLast(1)

    /** Pairs every entry with its estimate, its score and [token]'s own vote, ready to send to that guest. */
    fun items(entries: List<QueueEntry>, state: QueueState, token: String?, currentRemainingMs: Long = 0): List<QueueItem> =
        entries.zip(startsInMs(entries, currentRemainingMs)) { entry, wait ->
            QueueItem(entry, wait, state.score(entry.id), state.votes[entry.id]?.get(token) ?: 0)
        }
}
