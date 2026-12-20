package com.wheelsofsteel.jukebox.Shared.Model

/** Builds the address guests open (and the QR code encodes). */
object JoinUrl {
    /** Returns e.g. `http://192.168.1.20:8080/?code=AB3K`. */
    fun build(ip: String, code: String, port: Int = JukeboxConfig.SERVER_PORT): String =
        "http://$ip:$port/?code=$code"
}
