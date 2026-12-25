package com.example.quran.offscreen.standins

import com.example.quran.core.download.policy.DownloadNetwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Explicit connection events for the real app's download policy, never the host computer's network. */
object OffscreenNetwork {
    private val route = MutableStateFlow(DownloadNetwork.Unknown)
    private var enabled = false

    fun configure(value: DownloadNetwork?): StateFlow<DownloadNetwork>? {
        enabled = value != null
        if (value != null) route.value = value
        return route.takeIf { enabled }
    }

    fun move(value: String) {
        check(enabled) { "A network step requires downloadNetwork: Unknown, Offline, Wifi, Other or Vpn in the setup" }
        route.value = DownloadNetwork.valueOf(value)
        println("Scripted default download connection: ${route.value}")
    }
}
