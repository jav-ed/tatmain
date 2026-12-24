package com.example.quran.core.download.install.center

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

/** What can be used now, read from the disk again after every change of a receipt or of the catalogue ([catalogueChanged]). [packs] is the catalogue as it stands at that moment. */
internal class PackAvailability(private val store: DownloadStore, private val states: DownloadStates, private val builtIn: Set<String>, private val packs: () -> List<DownloadPack>) {
    private val catalogueRevision = MutableStateFlow(0L)
    private val _installed = MutableStateFlow<List<DownloadPack>?>(null)
    val installed = _installed.asStateFlow()
    private val byKind = MutableStateFlow<Map<AssetKind, Set<String>>?>(null)

    fun catalogueChanged() {
        catalogueRevision.value++
    }

    // A corrupted shared file can invalidate several receipts, including packs sharing other paths in those receipts.
    // Observe every availability mutation; collectLatest cancels stale disk checks without introducing another transfer queue.
    fun watch(scope: CoroutineScope) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            combine(store.availabilityChanges, catalogueRevision) { _, version -> version }.collectLatest { version ->
                val (revision, available) = store.availability(packs(), builtIn)
                if (revision != store.revision || version != catalogueRevision.value) return@collectLatest
                states.refresh(available.byKind.values.flatten().toSet())
                _installed.value = available.downloaded
                byKind.value = available.byKind
            }
        }
    }

    suspend fun downloadedIds(): List<String> {
        while (true) {
            coroutineContext.ensureActive()
            val version = catalogueRevision.value
            val (revision, available) = store.availability(packs(), builtIn)
            if (revision == store.revision && version == catalogueRevision.value) return available.downloaded.map { it.id }.distinct()
        }
    }

    /** Queue phases are not availability: a bulk removal or a fresh ownership request can change them before files change. */
    fun ids(kind: AssetKind) = byKind.filterNotNull().map { it[kind].orEmpty() }.distinctUntilChanged()
}
