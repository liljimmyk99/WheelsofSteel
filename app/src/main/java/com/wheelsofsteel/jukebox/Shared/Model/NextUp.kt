package com.wheelsofsteel.jukebox.Shared.Model

/** Decides whether a guest's song plays next, for the optional "your song is next" notice on the guest page. */
object NextUp {
    /**
     * True if the first entry of [entries] (play order, so the song after the current one) was added by [token].
     * A blank token never matches and autoplay entries never count.
     */
    fun isMine(entries: List<QueueEntry>, token: String): Boolean {
        val next = entries.firstOrNull() ?: return false
        return token.isNotBlank() && !next.isAutoplay && next.addedByToken == token
    }
}
