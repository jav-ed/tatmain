package com.example.quran.core.download.install.center

import androidx.compose.runtime.mutableStateMapOf
import com.example.quran.core.download.model.PackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Main-thread writer. SnapshotStateMap.toMap shares unchanged entries with the previous immutable map. */
internal class DownloadStates(initial: Map<String, PackState>) {
    private val entries = mutableStateMapOf<String, PackState>().apply { putAll(initial) }
    private val published = MutableStateFlow(entries.toMap())
    val states = published.asStateFlow()

    // Index phases on changes so the hub never walks thousands of idle entries to find a few active ones.
    private val ready = initial.filterValues { it == PackState.Ready }.keys.toMutableSet()
    private val active = initial.filterValues { it != PackState.NotYet && it != PackState.Ready }.keys.toMutableSet()
    val activeIds: Set<String> get() = active
    val readyIds: Set<String> get() = ready
    // Persist only pending requests. Keep their order independent of the snapshot map's traversal order.
    private val requests = initial.filterValues { it.pending() }.keys.toMutableSet()
    val open: Set<String> get() = requests

    fun applyChanges(changes: Map<String, PackState>) {
        if (changes.isEmpty()) return
        entries.putAll(changes)
        for ((id, state) in changes) {
            if (state == PackState.Ready) ready.add(id) else ready.remove(id)
            if (state != PackState.NotYet && state != PackState.Ready) active.add(id) else active.remove(id)
            if (state.pending()) requests.add(id) else requests.remove(id)
        }
        published.value = entries.toMap()
    }

    fun refresh(available: Set<String>) {
        val before = states.value
        val changed = buildMap {
            for (id in ready) if (id !in available) put(id, PackState.NotYet)
            for (id in available) if (before[id] == PackState.NotYet) put(id, PackState.Ready)
        }
        applyChanges(changed)
    }
}

private fun PackState.pending() = when (this) {
    PackState.Waiting, PackState.WaitingForWifi, is PackState.Working, is PackState.Paused -> true
    is PackState.Failed -> hasRequest
    PackState.Ready, PackState.NotYet -> false
}
