package com.wheelsofsteel.jukebox.Shared.Model

/**
 * How long session data may be kept after a session ends (SPEC: deleted 24 h after the session ends).
 *
 * Today nothing session-scoped is written to disk (see docs/sessions.md), and ending a session clears it all from memory at once,
 * so no sweep exists. If a feature ever persists session data, store the end time and delete once [isExpired] is true.
 */
class RetentionPolicy(private val now: () -> Long = System::currentTimeMillis) {
    /** True once [RETENTION_MS] has passed since [endedAtMs]. */
    fun isExpired(endedAtMs: Long): Boolean = now() - endedAtMs >= RETENTION_MS

    companion object {
        /** The retention window; one place to change it. */
        const val RETENTION_MS = 24L * 60 * 60 * 1000
    }
}
