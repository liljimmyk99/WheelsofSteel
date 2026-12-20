package com.wheelsofsteel.jukebox

import android.app.Application
import com.wheelsofsteel.jukebox.Shared.Service.NetworkAddressProvider
import com.wheelsofsteel.jukebox.Shared.Service.SessionManager

/** Application object; holds the app-wide services so the UI and (later) the server share one session. */
class JukeboxApp : Application() {
    val sessionManager = SessionManager()
    val networkAddressProvider by lazy { NetworkAddressProvider(this) }
}
