package com.example.quran.core.download.install

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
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

    /** Borrowed files have no receipt to remove. A failed transfer counts only if it left a request or partial data. */
    fun plan(
        downloaded: List<DownloadPack>,
        active: List<DownloadPack>,
        phases: Map<String, PackState>,
        builtIn: Set<String>,
        protectedIds: Set<String>,
    ): DownloadRemovalPlan {
        val installed = downloaded.filter { phases.getValue(it.id) == PackState.Ready }
        val unfinished = active.filter { pack ->
            val phase = phases.getValue(pack.id)
            pack.id !in builtIn && when (phase) {
                PackState.NotYet, PackState.Ready -> false
                is PackState.Failed -> phase.hasRequest || phase.keptBytes > 0
                else -> true
            }
        }
        val (retained, removable) = (installed + unfinished).partition { it.id in protectedIds }
        return DownloadRemovalPlan(removable, retained.map { it.title })
    }

    fun remove(packs: List<DownloadPack>, builtIn: Set<String>, protectedIds: Set<String>) {
        // Check the live protections again at confirmation. A font or voice can become selected while the sheet is open.
        for (pack in packs) {
            check(pack.id !in builtIn && pack.id !in protectedIds) {
                "Cannot remove ${pack.id}: this pack became protected after opening the confirmation"
            }
        }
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
