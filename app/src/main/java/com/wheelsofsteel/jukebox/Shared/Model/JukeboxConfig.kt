package com.wheelsofsteel.jukebox.Shared.Model

/** Tunable constants for sessions and the local server, kept together so they are easy to change. */
object JukeboxConfig {
    /** Port the tablet's web server listens on. [Guess] 8080; change here if it clashes. */
    const val SERVER_PORT = 8080

    /** Most guests one session accepts (spec: Scale). */
    const val MAX_GUESTS = 50

    /** Longest display name a guest may use. */
    const val MAX_NAME_LENGTH = 30

    /** Most songs the queue holds, so a runaway guest cannot grow it forever. [Guess] */
    const val MAX_QUEUE_SIZE = 200

    /** Longest title or artist accepted from a guest's add request. */
    const val MAX_TEXT_LENGTH = 200

    /** Most search results returned per source. */
    const val SEARCH_LIMIT = 30

    /** Most songs one library page returns. */
    const val LIBRARY_PAGE_SIZE = 50

    /** YouTube search needs at least this many characters, so typing does not burn quota on 1-letter queries. [Guess] */
    const val YOUTUBE_MIN_QUERY = 3

    /** Quota units we allow per day. The API default is 10,000: a search costs 100 and a lookup 1, so about 99 searches. [Guess] */
    const val YOUTUBE_DAILY_QUOTA = 10_000

    /** YouTube video category 10 = Music. [Guess] that this finds what guests want; set to null to search everything. */
    val YOUTUBE_MUSIC_CATEGORY: String? = "10"
}
