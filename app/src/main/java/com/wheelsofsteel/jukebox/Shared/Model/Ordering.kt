package com.wheelsofsteel.jukebox.Shared.Model

/** How the queue is ordered: the host picks one (spec: Voting). */
enum class OrderMode { FIRST_COME, BY_VOTES }

/**
 * Everything the queue order depends on. [entries] is the base order (first come, plus any host drags);
 * [votes] maps entry id -> guest token -> +1 or -1.
 */
data class QueueState(
    val entries: List<QueueEntry> = emptyList(),
    val votes: Map<String, Map<String, Int>> = emptyMap(),
    val mode: OrderMode = OrderMode.FIRST_COME,
    /** The host locked the queue: guests can still vote and watch, but cannot add songs. */
    val locked: Boolean = false,
) {
    /** Net votes (ups minus downs) for [entryId]. */
    fun score(entryId: String): Int = votes[entryId]?.values?.sum() ?: 0
}

/** Queue ordering rules, kept pure so they can be unit-tested. */
object Ordering {
    /**
     * The play order. FIRST_COME keeps the base order. BY_VOTES sorts by net votes, highest first,
     * with ties broken by time added (earlier first), then by base order.
     */
    fun order(state: QueueState): List<QueueEntry> = when (state.mode) {
        OrderMode.FIRST_COME -> state.entries
        OrderMode.BY_VOTES -> state.entries.sortedWith(compareByDescending<QueueEntry> { state.score(it.id) }.thenBy { it.addedAt })
    }
}
