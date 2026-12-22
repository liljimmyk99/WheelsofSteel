package com.wheelsofsteel.jukebox.Shared.Model

/** Tunable constants for sessions and the local server, kept together so they are easy to change. */
object JukeboxConfig {
    /** Port the tablet's web server listens on. [Guess] 8080; change here if it clashes. */
    const val SERVER_PORT = 8080

    /** Most guests one session accepts (spec: Scale). */
    const val MAX_GUESTS = 50
    /** Longest device id kept from a join request (the guest page sends 32 hex characters). */
    const val MAX_DEVICE_ID_LENGTH = 64

    /** Longest display name a guest may use. */
    const val MAX_NAME_LENGTH = 30

    /** Most songs the queue holds, so a runaway guest cannot grow it forever. [Guess] */
    const val MAX_QUEUE_SIZE = 200

    /** Name shown on songs the host adds from the tablet. [Guess] "Host". */
    const val HOST_NAME = "Host"

    /** Longest title or artist accepted from a guest's add request. */
    const val MAX_TEXT_LENGTH = 200

    /** Most search results returned per source. */
    const val SEARCH_LIMIT = 30

    /** Most songs one library page returns. */
    const val LIBRARY_PAGE_SIZE = 50

    /** Whether autoplay is on when the app starts. [Guess] on, so music never stops. */
    const val AUTOPLAY_DEFAULT = true

    /** Whether the explicit filter is on when the app starts. [Guess] off, the host opts in. */
    const val EXPLICIT_FILTER_DEFAULT = false

    /** Whether fair-play limits are on when the app starts. [Guess] off, the host opts in. */
    const val FAIR_PLAY_ENABLED_DEFAULT = false

    /** Songs one guest may have queued when the limit is on. [Guess] 3 (spec default, unconfirmed). */
    const val FAIR_PLAY_DEFAULT_LIMIT = 3

    /** Range the host can pick the limit from. [Guess] */
    const val FAIR_PLAY_MIN_LIMIT = 1
    const val FAIR_PLAY_MAX_LIMIT = 10

    /** Whether skip by vote is on when the app starts. [Guess] off, the host opts in. */
    const val SKIP_VOTE_ENABLED_DEFAULT = false

    /** Share of guests who must vote to skip the current song. [Guess] 50% (spec default, unconfirmed). */
    const val SKIP_VOTE_DEFAULT_PERCENT = 50

    /** Range and step the host picks the skip share from. [Guess] */
    const val SKIP_VOTE_MIN_PERCENT = 10
    const val SKIP_VOTE_MAX_PERCENT = 100
    const val SKIP_VOTE_STEP_PERCENT = 10

    /** Most library songs autoplay holds in its shuffle pool, so a huge library cannot use much memory. */
    const val AUTOPLAY_POOL_MAX = 2000

    /** Songs in a row that may fail to play before autoplay stops trying. [Guess] 3, so an unplayable library does not flicker forever. */
    const val AUTOPLAY_MAX_FAILURES = 3

    /** Strength of the black layer over a custom photo background so white text stays at 4.5:1 or better. [Guess] 0.6, see `Contrast`. */
    const val IMAGE_DIM_ALPHA = 0.6f
}
