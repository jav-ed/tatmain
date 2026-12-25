package com.example.quran.core.download.install

import com.example.quran.core.download.install.store.AvailablePacks
import com.example.quran.core.download.install.store.DownloadInventory
import com.example.quran.core.download.install.store.SharedFiles
import com.example.quran.core.download.install.store.WITHDRAWN_DRAWINGS
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import okio.FileSystem
import okio.HashingSource
import okio.Path
import okio.Path.Companion.toPath
import okio.blackholeSink
import okio.buffer
import okio.use

/**
 * What is on the phone, kept on the disk and nowhere else: the disk is the truth (Project_Manag/Docs/Investigation/Downloads/processing_And_State.md).
 * A pack is **ready** when matching receipts cover every expected file and each file has its size. A separate own receipt records what was explicitly requested.
 * An unfinished request keeps staged input and a file-identity claim, so a stop loses neither progress nor its shared cached bytes. [root] is the folder of the app's own files (on Android the app's folder on shared
 * storage, where the player already looks for its audio).
 */
class DownloadStore(val root: Path, private val files: FileSystem = FileSystem.SYSTEM) {
    constructor(root: String) : this(root.toPath())

    private val base = root / DOWNLOADS_DIR
    private val readyFolder = base / "ready"
    private val stagingFolder = base / ".staging"
    private val queueFile = base / "queue.txt"
    private val shared = SharedFiles(files, readyFolder, stagingFolder)
    private val _changes = MutableStateFlow(0L)
    private val _availabilityChanges = MutableStateFlow(0L)
    internal val changes = _changes.asStateFlow()
    internal val availabilityChanges = _availabilityChanges.asStateFlow()

    // Only the withdrawn catalogue entry owns these paths. A later upgrade must never resurrect its queue or receipt.
    internal suspend fun removeWithdrawnAdhan() = changeFiles {
        val id = "adhan_shalqar-2014"
        files.delete(readyFolder / "$id.ok", mustExist = false)
        files.deleteRecursively(stagingFolder / id, mustExist = false)
        files.delete(base / "adhan" / "shalqar-2014.webm", mustExist = false)
    }

    // The same for the drawn places taken out of the catalogue: only they own these paths.
    internal suspend fun removeWithdrawnDrawings() = changeFiles {
        for (id in WITHDRAWN_DRAWINGS) {
            files.delete(readyFolder / "drawing_$id.ok", mustExist = false)
            files.deleteRecursively(stagingFolder / "drawing_$id", mustExist = false)
            files.delete(root / "Pictures" / "Drawings" / "$id.json", mustExist = false)
        }
    }

    fun stagingOf(pack: DownloadPack): Path = stagingFolder / pack.stagingName

    fun pathOf(file: PackFile): Path = root / file.path

    internal fun markerOf(pack: DownloadPack): Path = shared.marker(pack)

    /** An explicit request owns a receipt; fully verified data may also be available through another requested pack. */
    fun owns(pack: DownloadPack): Boolean = shared.ownReady(pack)
    fun hasClaim(pack: DownloadPack): Boolean = shared.hasClaim(pack)
    fun sharedWithOthers(pack: DownloadPack): Boolean = shared.sharedWithOthers(pack)

    internal val revision: Long get() = _availabilityChanges.value

    /** A consistent disk/readiness view for the center; a later receipt revision makes this result stale rather than authoritative. */
    internal suspend fun availability(packs: List<DownloadPack>, builtIn: Set<String>): Pair<Long, AvailablePacks> {
        val context = coroutineContext
        return changeFiles {
            val inventory = DownloadInventory(files, this, shared, stagingFolder)
            val ready = mutableMapOf<AssetKind, MutableSet<String>>()
            val downloaded = mutableListOf<DownloadPack>()
            for (pack in packs) {
                context.ensureActive()
                // Verify ownership once under the same lock as availability. The hub reuses this snapshot.
                val included = pack.id in builtIn
                val owned = !included && inventory.owns(pack)
                if (!included && !inventory.isReady(pack, owned)) continue
                ready.getOrPut(pack.kind) { mutableSetOf() }.add(pack.id)
                if (owned) downloaded.add(pack)
            }
            revision to AvailablePacks(ready, downloaded)
        }
    }

    /** The large catalogue's disk work shares the install/removal lock and never blocks the player's main thread. */
    internal suspend fun catalogueStates(packs: List<DownloadPack>): Pair<Long, Map<String, PackState>> = changeFiles {
        revision to initialStates(packs, emptySet())
    }

    internal fun initialStates(packs: List<DownloadPack>, builtIn: Set<String>): Map<String, PackState> {
        val asked = savedQueue().toSet()
        val inventory = DownloadInventory(files, this, shared, stagingFolder)
        return packs.associate { pack -> pack.id to inventory.state(pack, asked, builtIn) }
    }

    private fun changed(availability: Boolean) {
        _changes.value += 1
        if (availability) _availabilityChanges.value += 1
    }

    /** An older catalogue's marker cannot declare new expected bytes ready, even when the file sizes happen to match. */
    fun isReady(pack: DownloadPack): Boolean = pack.files.all { file -> pathOf(file).let { files.exists(it) && files.metadata(it).size == installedBytes(pack, file) } } &&
        (owns(pack) || pack.files.all { shared.borrowed(pack, it) })

    /** The size a file must have on the disk: the catalogue's, or the one its receipt recorded where that may differ (null when there is no receipt). */
    private fun installedBytes(pack: DownloadPack, file: PackFile): Long? = if (file.sizeFromReceipt) shared.installedBytes(pack, file) else file.bytes

    private fun placedBytes(file: PackFile): Long = checkNotNull(files.metadata(pathOf(file)).size) { "A placed file has no size: ${file.path}" }

    /** Eligibility for offline preparation, not integrity proof: the installer still hashes every byte before publishing a receipt. */
    internal fun hasCompleteInput(pack: DownloadPack): Boolean {
        val staging = stagingOf(pack)
        return pack.files.withIndex().all { (index, file) ->
            // A file of unknown size is complete only once its transfer ended well and it got its finished name.
            if (file.sizeIsHint) return@all files.exists(staging / "$index$FILE_END")
            // What stands in its place may be the older version, even when it is as long.
            !file.olderStays && files.metadataOrNull(pathOf(file))?.size == file.bytes ||
                files.metadataOrNull(staging / "$index$FILE_END")?.size == file.bytes ||
                files.metadataOrNull(staging / "$index$PART_END")?.size == file.bytes
        }
    }

    /** The bytes that a stopped install keeps in its staging folder, finished files and the part of the one that was cut. */
    fun keptBytes(pack: DownloadPack): Long {
        val staging = stagingOf(pack)
        if (!files.exists(staging)) return 0
        return files.list(staging).filter { it.name.endsWith(FILE_END) || it.name.endsWith(PART_END) }.sumOf { files.metadata(it).size ?: 0L }
    }

    /** Writes the marker last, when every file is in place: one line `path|sha256|bytes` per file. */
    internal suspend fun markReady(pack: DownloadPack) = changeFiles {
        shared.writeReady(pack, ::placedBytes)
        shared.refresh()
        changed(availability = true)
    }

    /** Pin shared final paths before hashing them: a concurrent removal cannot delete data under the active installer. */
    internal suspend fun claim(pack: DownloadPack) = changeFiles { shared.claim(pack); changed(availability = false) }

    /** Staging claims and ready receipts share this lock with physical publication/removal; transfer and hashing do not hold it. */
    private suspend fun <T> changeFiles(action: () -> T): T = withContext(Dispatchers.Default) { shared.lock.withLock { action() } }

    /** Newly staged files are already verified; reused files were hashed while the claim protected them. The receipt is published last. */
    internal suspend fun publish(pack: DownloadPack, reused: Set<Int>, checkActive: () -> Unit) = changeFiles {
        val staging = stagingOf(pack)
        for ((index, file) in pack.files.withIndex()) {
            checkActive()
            if (index in reused) {
                check(files.metadataOrNull(pathOf(file))?.size == file.bytes) { "A claimed file disappeared before publication: pack=${pack.id}, path=${file.path}" }
            } else {
                val target = pathOf(file)
                target.parent?.let { files.createDirectories(it) }
                files.atomicMove(staging / "$index$FILE_END", target)
            }
        }
        checkActive()
        shared.writeReady(pack, ::placedBytes)
        discardStaging(pack)
        shared.refresh()
        changed(availability = true)
    }

    /** Lets go of an unfinished update: the version that is held stays as it is, with its receipt. */
    suspend fun abandonUpdate(pack: DownloadPack) = changeFiles {
        discardStaging(pack)
        shared.refresh()
        changed(availability = false)
    }

    /** The beginning of a held text file, where QuranEnc says which version it is. The cut can fall inside a letter, which only garbles the last one. */
    fun headOf(file: PackFile, bytes: Int): String =
        files.source(pathOf(file)).buffer().use { source -> source.request(bytes.toLong()); source.readUtf8(minOf(bytes.toLong(), source.buffer.size)) }

    /** The end of a held text file, where Tanzil says which version it is, without reading the whole of it. */
    fun tailOf(file: PackFile, bytes: Int): String {
        val path = pathOf(file)
        val size = checkNotNull(files.metadata(path).size) { "A held file has no size: $path" }
        return files.source(path).buffer().use { source -> source.skip((size - bytes).coerceAtLeast(0)); source.readUtf8() }
    }

    /** Release this request; another installed or unfinished pack retains the files it still needs. */
    suspend fun remove(pack: DownloadPack) = changeFiles {
        files.delete(markerOf(pack), mustExist = false)
        files.delete(shared.claimPath(pack), mustExist = false)
        shared.refresh()
        val retained = shared.referencedPaths()
        pack.files.filter { it.path !in retained }.forEach { files.delete(pathOf(it), mustExist = false) }
        discardStaging(pack)
        shared.refresh()
        changed(availability = true)
    }

    private fun discardStaging(pack: DownloadPack) {
        files.deleteRecursively(stagingOf(pack), mustExist = false)
    }

    /** No pack can advertise corrupted shared bytes as available. Prune other now-unowned files from those invalidated receipts too. */
    internal suspend fun invalidate(file: PackFile) = changeFiles {
        val affected = shared.invalidate(file.path)
        val retained = shared.referencedPaths()
        (affected.map { it.path } + file.path).distinct().filter { it == file.path || it !in retained }.forEach { path ->
            files.delete(root / path, mustExist = false)
        }
        changed(availability = true)
    }

    /** The SHA-256 of a file on the disk, read in pieces so a big file never sits in memory. */
    fun sha256Of(path: Path): String =
        HashingSource.sha256(files.source(path)).use { hashing ->
            hashing.buffer().readAll(blackholeSink())
            hashing.hash.hex()
        }

    /**
     * The bytes of an installed file, proven again against the catalog: its hash, or its size when the catalog has no hash for it. A file that
     * changed on the phone is removed and reported as changed: the app must not read text it cannot trust, and the reader gets it again with one tap.
     */
    suspend fun readVerified(pack: DownloadPack, file: PackFile): ByteArray {
        val path = pathOf(file)
        // Hash the same open source that supplies the returned bytes: removal/republication cannot substitute another file between two opens.
        val hashing = HashingSource.sha256(files.source(path))
        val bytes = hashing.buffer().use { it.readByteArray() }
        val found = hashing.hash.hex()
        if ((file.sha256 != null && found != file.sha256) || bytes.size.toLong() != installedBytes(pack, file)) {
            invalidate(file)
            remove(pack)
            throw DownloadFailure.ChangedAtSource(file.path.substringAfterLast('/'))
        }
        return bytes
    }

    /** The names under which packs are kept, finished or not ([DownloadPack.stagingName]): for a kind whose packs are only made when something of it is here. */
    internal suspend fun heldNames(): Set<String> = changeFiles {
        val finished = if (files.exists(readyFolder)) files.list(readyFolder).map { it.name.removeSuffix(".ok") } else emptyList()
        val begun = if (files.exists(stagingFolder)) files.list(stagingFolder).map { it.name } else emptyList()
        (finished + begun).toSet()
    }

    /** The ids the reader asked for that are not finished, kept so a restart can offer to continue them. */
    fun savedQueue(): List<String> {
        // An empty queue is saved as an empty file.
        if (files.metadataOrNull(queueFile)?.size == 0L) return emptyList()
        val text = files.readUnlessLost(queueFile, lines = true) ?: return emptyList()
        val ids = text.dropLast(1).split('\n')
        check(ids.all { it.isNotBlank() && '\r' !in it } && ids.distinct().size == ids.size) { "The saved download queue has blank, duplicate or malformed pack IDs: $queueFile" }
        // Old queued requests must not resurrect retired recordings or withdrawn drawings. Reject all other unknown IDs as usual.
        return ids.filterNot {
            it.startsWith("adhan:") && it.removePrefix("adhan:") in com.example.quran.core.prayer.adhan.AdhanVoices.retired ||
                it.startsWith("drawing:") && it.removePrefix("drawing:") in WITHDRAWN_DRAWINGS
        }
    }

    fun saveQueue(ids: List<String>) {
        require(ids.all { it.isNotBlank() && '\n' !in it && '\r' !in it } && ids.distinct().size == ids.size) { "A download queue needs unique, nonblank, one-line pack IDs: $ids" }
        // Saved with every tap on the thread that draws, so it does not wait for the disk. A power loss may cost the queue; the claims still show what was begun.
        files.writeAtomically(queueFile, ids.joinToString("") { "$it\n" }, onDisk = false)
    }

    companion object {
        const val DOWNLOADS_DIR = "Downloads"
        const val FILE_END = ".file"
        const val PART_END = ".part"
    }
}
