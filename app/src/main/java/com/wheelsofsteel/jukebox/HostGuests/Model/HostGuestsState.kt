package com.wheelsofsteel.jukebox.HostGuests.Model

/** One row on the host's guest list. */
data class HostGuestItem(val token: String, val name: String, val muted: Boolean)

/** What the guest list shows: everyone who joined and has not been kicked. */
data class HostGuestsState(val guests: List<HostGuestItem> = emptyList())
