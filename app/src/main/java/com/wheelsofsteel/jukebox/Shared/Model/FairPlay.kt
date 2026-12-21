package com.wheelsofsteel.jukebox.Shared.Model

/**
 * Fair-play limit: how many songs one guest may have waiting at once. A song that starts playing leaves
 * the queue, so it stops counting and frees a slot at once. Autoplay songs have no guest token and never count.
 */
object FairPlay {
    /** How many entries [token] has waiting in [entries]. */
    fun count(entries: List<QueueEntry>, token: String): Int =
        if (token.isBlank()) 0 else entries.count { it.addedByToken == token }

    /** True if [token] may not add another song under [limit] (0 means no limit). */
    fun atLimit(entries: List<QueueEntry>, token: String, limit: Int): Boolean = limit > 0 && count(entries, token) >= limit

    /**
     * Milliseconds until [token]'s next song starts playing, which is when a slot frees: the estimate of that
     * guest's first entry in play order. Null if they have nothing queued. [items] must be in play order.
     */
    fun slotFreesInMs(items: List<QueueItem>, token: String): Long? =
        if (token.isBlank()) null else items.firstOrNull { it.entry.addedByToken == token }?.startsInMs

    /** One guest's quota as pushed to them; [limit] 0 means the host has no limit. */
    fun quota(items: List<QueueItem>, token: String, limit: Int): GuestQuota =
        GuestQuota(count(items.map { it.entry }, token), limit, slotFreesInMs(items, token))
}

/** What a guest sees about the limit: [count] queued, [limit] allowed (0 = none) and when a slot frees ([slotFreesInMs], null if nothing queued). */
data class GuestQuota(val count: Int, val limit: Int, val slotFreesInMs: Long?)
