package com.example.quran.core.download.policy

/** The default route, without inspecting a location, SSID or other networks. Unknown never qualifies as Wi-Fi. */
enum class DownloadNetwork { Unknown, Offline, Wifi, Other, Vpn }

data class DownloadPolicyState(val wifiOnly: Boolean, val network: DownloadNetwork, val canChoose: Boolean) {
    val allowsTransfer: Boolean get() = !wifiOnly || network == DownloadNetwork.Wifi
}
