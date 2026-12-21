package com.example.quran.core.download.install.center

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A selected optional resource must be replaced explicitly before any screen can remove its request. Each owner (the fonts, the adhan voices) names the packs it
 * holds with the reason, and a new list from the same owner replaces its last one. [known] says whether the center knows an id.
 */
internal class DownloadProtections(private val known: (String) -> Boolean) {
    private val owners = mutableMapOf<String, Map<String, String>>()
    private val _reasons = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Every protected pack with its reason, from all owners. */
    val reasons: StateFlow<Map<String, String>> = _reasons.asStateFlow()

    fun protect(reasons: Map<String, String>, owner: String) {
        val unknown = reasons.keys.filterNot(known)
        check(unknown.isEmpty()) { "Cannot protect unknown download IDs: $unknown" }
        owners[owner] = reasons
        _reasons.value = owners.values.flatMap { it.entries }.associate { it.toPair() }
    }

    /** Stops when a ready pack that an owner holds is about to be let go ([action] is "discard" or "remove"). */
    fun checkMayLetGo(id: String, ready: Boolean, action: String) {
        check(!ready || id !in _reasons.value) { "Cannot $action $id: ${_reasons.value[id]}" }
    }
}
