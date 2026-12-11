package com.example.quran.core.download.policy

import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.CancellationException

/** A policy hold is not a failed request. The center retains it in its consented queue. */
class WifiRequired : CancellationException("The download is held by the Wi-Fi-only policy; no new connection is permitted")

/** Gate the actual network boundary too: cached inputs may disappear after the queue's local-work eligibility check. */
class PolicyFileFetcher(private val delegate: FileFetcher, private val policy: DownloadPolicy) : FileFetcher {
    override suspend fun fetch(request: FetchRequest): FetchResult {
        val wifiOnly = policy.state.value.wifiOnly
        checkConnection(wifiOnly)
        return delegate.fetch(request.copy(
            onStart = { validator -> checkConnection(wifiOnly); request.onStart(validator) },
            onBytes = { bytes -> checkConnection(wifiOnly); request.onBytes(bytes) }, requiresWifi = wifiOnly,
            beforeSend = { checkConnection(wifiOnly); request.beforeSend() }))
    }

    private fun checkConnection(wifiBound: Boolean) {
        if (!policy.allowsTransfer || (policy.state.value.wifiOnly && !wifiBound)) throw WifiRequired()
    }
}
