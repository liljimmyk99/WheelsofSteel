package com.wheelsofsteel.jukebox.Shared.Model

/** Tunable constants for sessions and the local server, kept together so they are easy to change. */
object JukeboxConfig {
    /** Port the tablet's web server listens on. [Guess] 8080; change here if it clashes. */
    const val SERVER_PORT = 8080

    /** Most guests one session accepts (spec: Scale). */
    const val MAX_GUESTS = 50

    /** Longest display name a guest may use. */
    const val MAX_NAME_LENGTH = 30
}
