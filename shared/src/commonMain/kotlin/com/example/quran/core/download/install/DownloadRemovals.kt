package com.example.quran.core.download.install

import com.example.quran.core.download.model.DownloadPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DownloadRemovalProgress(val completed: Int, val total: Int, val ids: Set<String>)
class DownloadRemovalPlan(val packs: List<DownloadPack>, val retained: List<String>)

/** The queue stops and joins its installer before cleanup. Shared-file receipts remain the authority for what each removal may delete. */
internal class DownloadRemovals(
    private val store: DownloadStore,
    private val scope: CoroutineScope,
    private val before: suspend (Set<String>) -> Unit,
    private val after: (Set<String>) -> Unit,
) {
    private val _state = MutableStateFlow<DownloadRemovalProgress?>(null)
    val state = _state.asStateFlow()

    fun remove(packs: List<DownloadPack>) {
        check(state.value == null) { "A bulk download removal is already running" }
        check(packs.isNotEmpty()) { "Bulk removal requires at least one extra download request" }
        val initial = DownloadRemovalProgress(0, packs.size, packs.map { it.id }.toSet())
        _state.value = initial
        scope.launch {
            try {
                before(packs.map { it.id }.toSet())
                for ((index, pack) in packs.withIndex()) {
                    store.remove(pack)
                    _state.value = initial.copy(completed = index + 1)
                }
            } finally {
                _state.value = null
                after(initial.ids)
            }
        }
    }
}
