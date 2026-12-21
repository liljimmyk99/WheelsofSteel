package com.wheelsofsteel.jukebox.Shared.Model

/**
 * Best-effort explicit detection. Android's music library has no explicit flag, so a local song counts as
 * explicit only when its title says so in brackets, e.g. "Song (Explicit)" or "Song [Explicit Version]".
 * YouTube songs are flagged when the Data API reports the video as age-restricted. It can miss songs;
 * the host screen says so.
 */
object ExplicitFilter {
    private val tagged = Regex("""[(\[][^)\]]*\bexplicit\b[^)\]]*[)\]]""", RegexOption.IGNORE_CASE)
    private val notExplicit = Regex("""\b(non-explicit|not explicit|clean)\b""", RegexOption.IGNORE_CASE)

    /** True if [title] carries an "(Explicit)" style tag. */
    fun titleLooksExplicit(title: String): Boolean = tagged.containsMatchIn(title) && !notExplicit.containsMatchIn(title)

    /** True if the song should be blocked while the filter is on. */
    fun isExplicit(song: Song): Boolean = song.explicit || titleLooksExplicit(song.title)
}
