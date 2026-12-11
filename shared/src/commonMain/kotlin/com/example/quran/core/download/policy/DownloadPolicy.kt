package com.example.quran.core.download.policy

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The reader's policy applies immediately; writes are ordered, so a slower earlier save cannot replace the latest choice. */
class DownloadPolicy(private val store: DownloadSettingsStore, private val network: StateFlow<DownloadNetwork>?, scope: CoroutineScope) {
    private val _state = MutableStateFlow(DownloadPolicyState(false, network?.value ?: DownloadNetwork.Unknown, network != null))
    val state = _state.asStateFlow()
    // The transfer thread checks the platform's latest value, without waiting for the UI collector to run.
    val allowsTransfer: Boolean get() = !state.value.wifiOnly || network?.value == DownloadNetwork.Wifi
    private val saves = Channel<Boolean>(Channel.UNLIMITED)
    private var loaded = false

    init {
        if (network != null) scope.launch(start = CoroutineStart.UNDISPATCHED) {
            network.collect { route -> _state.update { it.copy(network = route) } }
        }
        scope.launch { for (value in saves) store.saveWifiOnly(value) }
    }

    suspend fun load() {
        check(!loaded) { "The download policy has already been loaded" }
        val saved = store.loadWifiOnly()
        _state.update { it.copy(wifiOnly = saved) }
        loaded = true
    }

    fun chooseWifiOnly(value: Boolean) {
        check(loaded) { "Cannot change the download policy before its saved choice is loaded" }
        check(!value || state.value.canChoose) { "This platform cannot report its connection, so Wi-Fi-only downloads cannot be enabled" }
        _state.update { it.copy(wifiOnly = value) }
        check(saves.trySend(value).isSuccess) { "Cannot save the Wi-Fi-only download choice: its persistence channel is closed" }
    }
}
