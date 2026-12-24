package com.example.quran.core.download.install.store

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import okio.FileMetadata
import okio.FileSystem
import okio.Path

/** Availability includes borrowed files. Storage and cleanup only count explicit receipts. */
internal class AvailablePacks(
    val byKind: Map<AssetKind, Set<String>>,
    val downloaded: List<DownloadPack>,
)

/** One bulk operation's disk view. The store's mutation lock protects receipts; this cache never outlives that operation. */
internal class DownloadInventory(
    private val files: FileSystem,
    private val store: DownloadStore,
    shared: com.example.quran.core.download.install.store.SharedFiles,
    staging: Path,
) {
    private val ready = shared.readyInventory()
    private val staged = if (files.exists(staging)) files.list(staging).mapTo(mutableSetOf()) { it.name } else emptySet()
    private val metadata = mutableMapOf<Path, FileMetadata?>()

    fun owns(pack: DownloadPack): Boolean = ready.owns(pack)

    fun isReady(pack: DownloadPack, owned: Boolean): Boolean {
        // Unowned loose files cannot make a download ready. Most catalogue entries need no file stat at all.
        if (!owned && !ready.canBorrow(pack)) return false
        return pack.files.all { file ->
            val path = store.pathOf(file)
            if (path !in metadata) metadata[path] = files.metadataOrNull(path)
            metadata[path]?.size == (if (file.sizeFromReceipt) ready.installedBytes(pack, file) else file.bytes)
        }
    }

    fun state(pack: DownloadPack, asked: Set<String>, builtIn: Set<String>): PackState {
        if (pack.id in builtIn) return PackState.Ready
        val owned = owns(pack)
        if (owned && isReady(pack, owned)) return PackState.Ready
        val kept = if (pack.stagingName in staged) store.keptBytes(pack) else 0L
        if (pack.id in asked || pack.stagingName in staged && store.hasClaim(pack) || kept > 0) return PackState.Paused(kept)
        return if (!owned && isReady(pack, owned)) PackState.Ready else PackState.NotYet
    }
}
