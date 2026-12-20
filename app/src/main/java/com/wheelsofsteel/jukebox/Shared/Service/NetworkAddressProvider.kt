package com.wheelsofsteel.jukebox.Shared.Service

import android.content.Context
import android.net.ConnectivityManager
import java.net.Inet4Address
import java.net.NetworkInterface

/** Finds the tablet's local IPv4 address, which guests on the same Wi-Fi or hotspot connect to. */
class NetworkAddressProvider(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    /**
     * Returns the address of the active network, or, when the tablet is itself the hotspot (no active
     * network), the first private IPv4 address on any interface. Null if there is none.
     */
    fun currentIpv4(): String? = fromActiveNetwork() ?: fromInterfaces()

    private fun fromActiveNetwork(): String? {
        val network = connectivity.activeNetwork ?: return null
        val addresses = connectivity.getLinkProperties(network)?.linkAddresses.orEmpty()
        return addresses.map { it.address }.filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress }?.hostAddress
    }

    private fun fromInterfaces(): String? =
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { it.isSiteLocalAddress }?.hostAddress
}
