package com.wheelsofsteel.jukebox.Shared.Service

import com.wheelsofsteel.jukebox.Shared.Model.JukeboxConfig
import com.wheelsofsteel.jukebox.Shared.Model.PlayerBackground
import com.wheelsofsteel.jukebox.Shared.Model.ThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The host's switches. Kept in memory for now (they reset when the app restarts), except the player background, which [onBackgroundChanged] saves. */
class HostSettings(
    initialBackground: PlayerBackground = PlayerBackground.Theme,
    private val onBackgroundChanged: (PlayerBackground) -> Unit = {},
) {
    private val autoplay = MutableStateFlow(JukeboxConfig.AUTOPLAY_DEFAULT)

    /** Play songs from the tablet's library when the queue runs out. */
    val autoplayEnabled: StateFlow<Boolean> = autoplay

    /** Turns autoplay on or off. */
    fun setAutoplayEnabled(enabled: Boolean) { autoplay.value = enabled }

    private val background = MutableStateFlow(initialBackground)

    /** What fills the player background; guests never see it (they keep the theme's colors). */
    val playerBackground: StateFlow<PlayerBackground> = background

    /** Sets the player background and saves it for the next session. */
    fun setPlayerBackground(value: PlayerBackground) {
        background.value = value
        onBackgroundChanged(value)
    }

    private val theme = MutableStateFlow(ThemeId.DEFAULT)

    /** The look of the tablet and every guest phone. */
    val currentTheme: StateFlow<ThemeId> = theme

    /** Switches the theme; the server pushes it to guests at once. */
    fun setTheme(id: ThemeId) { theme.value = id }

    private val explicitFilter = MutableStateFlow(JukeboxConfig.EXPLICIT_FILTER_DEFAULT)

    /** Block explicit songs from search, the queue and autoplay (best effort, see `ExplicitFilter`). */
    val explicitFilterEnabled: StateFlow<Boolean> = explicitFilter

    /** Turns the explicit filter on or off. */
    fun setExplicitFilterEnabled(enabled: Boolean) { explicitFilter.value = enabled }

    private val fairPlay = MutableStateFlow(JukeboxConfig.FAIR_PLAY_ENABLED_DEFAULT)

    /** Cap how many songs one guest can have queued (see `FairPlay`). */
    val fairPlayEnabled: StateFlow<Boolean> = fairPlay

    /** Turns the fair-play limit on or off. */
    fun setFairPlayEnabled(enabled: Boolean) { fairPlay.value = enabled }

    private val skipVote = MutableStateFlow(JukeboxConfig.SKIP_VOTE_ENABLED_DEFAULT)

    /** Let guests vote to skip the current song (see `SkipVote`). */
    val skipVoteEnabled: StateFlow<Boolean> = skipVote

    /** Turns skip by vote on or off. */
    fun setSkipVoteEnabled(enabled: Boolean) { skipVote.value = enabled }

    private val skipPercent = MutableStateFlow(JukeboxConfig.SKIP_VOTE_DEFAULT_PERCENT)

    /** The share of guests (in percent) whose votes skip a song. */
    val skipVotePercent: StateFlow<Int> = skipPercent

    /** Sets the skip share, kept within the allowed range. */
    fun setSkipVotePercent(value: Int) { skipPercent.value = value.coerceIn(JukeboxConfig.SKIP_VOTE_MIN_PERCENT, JukeboxConfig.SKIP_VOTE_MAX_PERCENT) }

    private val maxSongs = MutableStateFlow(JukeboxConfig.FAIR_PLAY_DEFAULT_LIMIT)

    /** The number of songs per guest used while the limit is on. */
    val maxSongsPerGuest: StateFlow<Int> = maxSongs

    /** Sets the per-guest limit, kept within the allowed range. */
    fun setMaxSongsPerGuest(value: Int) { maxSongs.value = value.coerceIn(JukeboxConfig.FAIR_PLAY_MIN_LIMIT, JukeboxConfig.FAIR_PLAY_MAX_LIMIT) }
}
