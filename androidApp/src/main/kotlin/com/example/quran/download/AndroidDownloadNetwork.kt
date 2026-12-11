package com.example.quran.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.quran.core.download.policy.DownloadNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One observer for the application process. Capability callbacks describe the default route; no SSID or location is read. */
class AndroidDownloadNetwork(context: Context) {
    private val manager = checkNotNull(context.getSystemService(ConnectivityManager::class.java)) { "Android has no connectivity service for the download policy" }
    private val _state = MutableStateFlow(DownloadNetwork.Unknown)
    val state = _state.asStateFlow()
    private var current: Network? = null
    private var capabilities: NetworkCapabilities? = null
    private var blocked = false
    @Volatile private var wifi: Network? = null
    fun wifiNetwork(): Network? = wifi

    init {
        manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                current = network
                capabilities = null
                blocked = false
                wifi = null
                _state.value = DownloadNetwork.Unknown
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                if (network != current) return
                capabilities = networkCapabilities
                update()
            }

            override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                if (network != current) return
                this@AndroidDownloadNetwork.blocked = blocked
                update()
            }

            override fun onLost(network: Network) {
                if (network != current) return
                current = null
                capabilities = null
                wifi = null
                _state.value = DownloadNetwork.Offline
            }
        })
        // Started with no network at all (Wi-Fi and mobile data both off), the callback never fires, so the state would stay Unknown and no screen would say "no connection" (seen on the owner's phone, 2026-10-30).
        if (manager.activeNetwork == null) _state.value = DownloadNetwork.Offline
    }

    private fun update() {
        val caps = capabilities ?: return
        val route = when {
            blocked || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> DownloadNetwork.Offline
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> DownloadNetwork.Vpn
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> DownloadNetwork.Wifi
            else -> DownloadNetwork.Other
        }
        wifi = current.takeIf { route == DownloadNetwork.Wifi }
        _state.value = route
    }
}
