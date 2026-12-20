package com.wheelsofsteel.jukebox.Shared.Service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address
import java.net.NetworkInterface

/** Finds the tablet's local IPv4 address, which guests on the same Wi-Fi or hotspot connect to. */
class NetworkAddressProvider(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    /**
     * Returns the address of the Wi-Fi or Ethernet network the tablet is on or, when the tablet is
     * itself the hotspot, the address of its hotspot interface. Cellular is ignored because guests
     * cannot reach it. Null if there is no usable network.
     */
    fun currentIpv4(): String? = fromLocalNetwork() ?: fromHotspotInterface()

    private fun fromLocalNetwork(): String? {
        val network = connectivity.activeNetwork ?: return null
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return null
        val local = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        if (!local) return null
        val addresses = connectivity.getLinkProperties(network)?.linkAddresses.orEmpty()
        return addresses.map { it.address }.filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress }?.hostAddress
    }

    /** Hotspot interfaces are not an "active network"; their names vary by vendor (ap0, wlan1, swlan0...). */
    private fun fromHotspotInterface(): String? =
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { it.isUp && !it.isLoopback && HOTSPOT_PREFIXES.any(it.name::startsWith) }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { it.isSiteLocalAddress }?.hostAddress

    private companion object {
        val HOTSPOT_PREFIXES = listOf("ap", "wlan", "swlan", "softap")
    }
}
