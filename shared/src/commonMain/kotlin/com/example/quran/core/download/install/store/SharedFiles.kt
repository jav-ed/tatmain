package com.example.quran.core.download.install.store

import com.example.quran.core.download.install.readUnlessLost
import com.example.quran.core.download.install.writeAtomically
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import okio.FileSystem
import okio.Path
import kotlin.collections.forEach

/** What a record holds in the place of the hash for a file that is held by its size. */
private const val NO_HASH = "-"

/** Identity belongs to the trusted catalogue, independently of the pack asking for the same bytes. */
internal data class FileIdentity(val path: String, val sha256: String?, val bytes: Long)

internal data class ReadyReferences(
    val byOwner: Map<String, Set<com.example.quran.core.download.install.store.FileIdentity>>,
    val byFile: Map<com.example.quran.core.download.install.store.FileIdentity, Set<String>>,
    private val records: Map<String, String>,
) {
    // Exact receipt order/content remains part of explicit ownership, even when the same identities occur elsewhere.
    fun owns(pack: DownloadPack): Boolean = records[pack.stagingName]?.let { recordMatches(pack, it) } == true

    /** The size a file of unknown size had when it was installed, from the receipt of the pack that owns it. */
    fun installedBytes(pack: DownloadPack, file: PackFile): Long? = byOwner[pack.stagingName]?.firstOrNull { it.path == file.path }?.bytes
    fun canBorrow(pack: DownloadPack): Boolean = pack.files.all { file ->
        byFile[com.example.quran.core.download.install.store.FileIdentity(file.path, file.sha256, file.bytes)]?.any { it != pack.stagingName } == true
    }
}

/**
 * Receipts keep installed data; staging claims keep data needed by an unfinished request. Mutations run under [lock], shared by the store.
 * Readiness uses an immutable, thread-safe index rather than reparsing every receipt for every row. No unrequested receipt is created for borrowed data.
 */
internal class SharedFiles(private val files: FileSystem, private val ready: Path, private val staging: Path) {
    val lock = Mutex()
    private val references = MutableStateFlow(readReady())
    private val claims = MutableStateFlow(readClaims())

    fun marker(pack: DownloadPack): Path = ready / "${pack.stagingName}.ok"
    fun claimPath(pack: DownloadPack): Path = staging / pack.stagingName / CLAIM
    fun hasClaim(pack: DownloadPack): Boolean = files.exists(claimPath(pack))

    fun ownReady(pack: DownloadPack): Boolean = files.exists(marker(pack)) && recordMatches(pack, files.read(marker(pack)) { readUtf8() })

    fun installedBytes(pack: DownloadPack, file: PackFile): Long? = references.value.installedBytes(pack, file)

    /** The caller still checks the final file's size. Missing owner receipts cannot keep a borrowed ready state alive. */
    fun borrowed(pack: DownloadPack, file: PackFile): Boolean = references.value.byFile[identity(file)]
        ?.any { owner -> owner != pack.stagingName && files.exists(ready / "$owner.ok") } == true

    fun claim(pack: DownloadPack) {
        refresh()
        val peers = identities(pack.stagingName)
        for (file in pack.files) {
            val wanted = identity(file)
            val conflicts = peers.filter { it.path == wanted.path && it != wanted }
            check(conflicts.isEmpty()) { "Download identity conflict: pack=${pack.id}, requested=$wanted, other downloads retain=$conflicts" }
        }
        files.writeAtomically(claimPath(pack), record(pack))
        refresh()
    }

    /** [placedBytes] says how big a file of unknown size is in its place: the receipt keeps that size, since the catalogue only guessed it. */
    fun writeReady(pack: DownloadPack, placedBytes: (PackFile) -> Long) {
        files.writeAtomically(marker(pack), record(pack, placedBytes))
    }

    /** Invalidate every receipt that relied on corrupted bytes. Claims stay resumable, but none makes data available. */
    fun invalidate(path: String): Set<com.example.quran.core.download.install.store.FileIdentity> {
        refresh()
        val affected = references.value.byOwner.filterValues { entries -> entries.any { it.path == path } }
        affected.keys.forEach { owner ->
            files.delete(ready / "$owner.ok", mustExist = false)
        }
        refresh()
        return affected.values.flatten().toSet()
    }

    /** Called after the owner's receipt/claim is removed, while the same mutation lock still protects the reference check and deletion. */
    fun referencedPaths(): Set<String> = identities().mapTo(mutableSetOf()) { it.path }

    fun sharedWithOthers(pack: DownloadPack): Boolean {
        val paths = pack.files.mapTo(mutableSetOf()) { it.path }
        return identities(pack.stagingName).any { it.path in paths }
    }

    fun refresh() {
        val next = readReady()
        if (next != references.value) references.value = next
        claims.value = readClaims()
    }

    /** Fresh receipt contents for one locked bulk read; never retained across an install/removal revision. */
    fun readyInventory(): ReadyReferences = readReady()

    private fun identities(excludingOwner: String? = null): Set<com.example.quran.core.download.install.store.FileIdentity> {
        val installed = references.value.byOwner.filterKeys { it != excludingOwner }.values.flatten()
        val unfinished = claims.value.filterKeys { it != excludingOwner }.values.flatten()
        return (installed + unfinished).toSet()
    }

    private fun readClaims(): Map<String, Set<com.example.quran.core.download.install.store.FileIdentity>> = if (!files.exists(staging)) emptyMap() else
        files.list(staging).mapNotNull { folder ->
            val claim = folder / CLAIM
            files.readUnlessLost(claim, lines = true)?.let { folder.name to readRecord(claim, it) }
        }.toMap()

    private fun readReady(): com.example.quran.core.download.install.store.ReadyReferences {
        val records = if (!files.exists(ready)) emptyMap() else files.list(ready).filter { it.name.endsWith(".ok") }.mapNotNull { path ->
            files.readUnlessLost(path, lines = true)?.let { path.name.removeSuffix(".ok") to it }
        }.toMap()
        val owners = records.mapValues { (owner, text) -> readRecord(ready / "$owner.ok", text) }
        val byFile = mutableMapOf<com.example.quran.core.download.install.store.FileIdentity, MutableSet<String>>()
        owners.forEach { (owner, entries) -> entries.forEach { file -> byFile.getOrPut(file) { mutableSetOf() }.add(owner) } }
        return com.example.quran.core.download.install.store.ReadyReferences(owners, byFile, records)
    }

    private fun readRecord(path: Path, text: String): Set<com.example.quran.core.download.install.store.FileIdentity> {
        check(text.isNotEmpty() && text.endsWith('\n')) { "Incomplete download identity record: $path" }
        val entries = text.dropLast(1).split('\n').mapIndexed { index, line ->
            val fields = line.split('|')
            check(fields.size == 3) { "Download record must contain path|sha256|bytes: $path, line=${index + 1}" }
            val bytes = fields[2].toLongOrNull()
            // A file held by its size has no hash; the record says so with a dash, which is no hash.
            val hashed = fields[1].length == 64 && fields[1].all { it in '0'..'9' || it in 'a'..'f' }
            check(fields[0].isNotBlank() && '\\' !in fields[0] && fields[0].split('/').all { it.isNotEmpty() && it != "." && it != ".." } &&
                (hashed || fields[1] == NO_HASH) && bytes != null && bytes > 0) {
                "Invalid download identity: record=$path, line=${index + 1}, fields=$fields"
            }
            com.example.quran.core.download.install.store.FileIdentity(fields[0], fields[1].takeIf { hashed }, checkNotNull(bytes))
        }
        check(entries.map { it.path }.distinct().size == entries.size) { "A download identity record repeats a target path: $path" }
        return entries.toSet()
    }

    private fun identity(file: PackFile) = FileIdentity(file.path, file.sha256, file.bytes)

    private companion object { const val CLAIM = "files.claim" }
}

private fun record(pack: DownloadPack, placedBytes: (PackFile) -> Long = { it.bytes }): String {
    check(pack.files.map { it.path }.distinct().size == pack.files.size) { "Download ${pack.id} repeats a target path" }
    return pack.files.joinToString("") { "${it.path}|${it.sha256 ?: NO_HASH}|${if (it.sizeIsHint) placedBytes(it) else it.bytes}\n" }
}

/** The receipt on the disk says what the catalogue says. A file of unknown size, and one of which an older version stays, match with any size above zero: the receipt keeps the size that was installed. */
private fun recordMatches(pack: DownloadPack, text: String): Boolean {
    if (pack.files.none { it.sizeFromReceipt }) return text == record(pack)
    val lines = text.removeSuffix("\n").split('\n')
    return text.endsWith('\n') && lines.size == pack.files.size && pack.files.zip(lines).all { (file, line) ->
        val fields = line.split('|')
        fields.size == 3 && fields[0] == file.path && fields[1] == (file.sha256 ?: NO_HASH) &&
            if (file.sizeFromReceipt) (fields[2].toLongOrNull() ?: 0L) > 0L else fields[2] == file.bytes.toString()
    }
}
