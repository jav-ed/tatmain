package com.example.quran.core.download.install

import kotlinx.coroutines.Dispatchers
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.model.StagedFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.transfer.isStrongEtag
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import kotlin.coroutines.coroutineContext

/**
 * Puts one pack on the phone in stages that are each saved and each safe to run again: fetch every file into the staging folder, hold each
 * one against the hash the catalog names, make the kind ready if it needs that, move the files to their places and mark the pack ready.
 * A stop at any moment (the reader paused, the app closed, the connection went) leaves the staging folder as it is and the next try continues from it:
 * finished files are not fetched again, a cut file is continued from its byte when the server allows it.
 *
 * A file whose bytes differ from the catalog is never placed: the staging is deleted and the install ends with [DownloadFailure.ChangedAtSource]
 * (Project_Manag/Docs/Decisions/downloads.md, the same hard stop the build has for the Quran text).
 *
 * [freeBytes] says how much room the phone has, or null where the platform cannot say, then the room is not checked.
 */
class PackInstaller(
    private val fetcher: FileFetcher,
    private val store: DownloadStore,
    private val files: FileSystem = FileSystem.SYSTEM,
    /** What a pack needs on the phone besides its own files, fetched first: the pack is not ready without it. Today the ayah times of the voice of a surah (QudTimesStore). */
    private val alongside: suspend (DownloadPack, (Retry) -> Unit) -> Unit = { _, _ -> },
    private val freeBytes: () -> Long? = { null },
) {
    // Hashing and disk work must not block the main thread. Progress is consumed through DownloadCenter's thread-safe StateFlow.
    suspend fun install(pack: DownloadPack, onProgress: (InstallProgress) -> Unit) = withContext(Dispatchers.Default) {
        onProgress(InstallProgress.Starting)
        store.claim(pack)
        try {
            alongside(pack) { onProgress(InstallProgress.TryingAgain(it)) }
            installClaimed(pack, onProgress)
        } catch (changed: DownloadFailure.ChangedAtSource) {
            // This also covers a fetcher/processor that detects changed input itself: failed integrity must release the unfinished claim. The version an update was to replace stays.
            if (pack.files.all { it.olderStays } && store.owns(pack) && store.isReady(pack)) store.abandonUpdate(pack) else store.remove(pack)
            throw changed
        }
    }

    private suspend fun installClaimed(pack: DownloadPack, onProgress: (InstallProgress) -> Unit) {
        val staging = store.stagingOf(pack)
        // A claim pins existing final paths while their bytes are proved again. They stay where the player and other packs read them.
        val reused = reusableFiles(pack)
        val missing = pack.files.withIndex().filter { it.index !in reused }.sumOf { (index, file) ->
            val kept = files.metadataOrNull(staging / "$index${DownloadStore.FILE_END}")?.size
                ?: files.metadataOrNull(staging / "$index${DownloadStore.PART_END}")?.size ?: 0L
            maxOf(0L, file.bytes - kept)
        }
        freeBytes()?.let { free -> if (free < missing + missing / ROOM_MARGIN_DIVISOR) throw DownloadFailure.NoRoom(missing + missing / ROOM_MARGIN_DIVISOR) }

        fetchAll(pack, staging, reused, onProgress)
        check(pack, staging, reused, onProgress)
        onProgress(InstallProgress.Placing)
        val context = coroutineContext
        store.publish(pack, reused) { context.ensureActive() }
    }

    // This also recovers a stop between final moves from older app versions: valid placed bytes are reused, never moved out of a shared location.
    private suspend fun reusableFiles(pack: DownloadPack): Set<Int> {
        val reused = mutableSetOf<Int>()
        for ((index, file) in pack.files.withIndex()) {
            coroutineContext.ensureActive()
            // A file of unknown size, or one that may be the older version, is fetched and judged again every time: a leftover cannot be told from the right file by its length.
            if (file.sizeFromReceipt) continue
            val target = store.pathOf(file)
            if (!files.exists(target)) continue
            // A power loss can leave a placed file with its name and no bytes. That is not a changed source: fetch it again.
            if (files.metadata(target).size == 0L) { store.invalidate(file); continue }
            if (files.metadata(target).size != file.bytes || (file.sha256 != null && store.sha256Of(target) != file.sha256)) {
                store.invalidate(file)
                reject(file)
            }
            reused.add(index)
        }
        return reused
    }

    private suspend fun fetchAll(pack: DownloadPack, staging: Path, reused: Set<Int>, onProgress: (InstallProgress) -> Unit) {
        var finished = 0L
        for ((index, file) in pack.files.withIndex()) {
            coroutineContext.ensureActive()
            if (index in reused) {
                finished += file.bytes
                onProgress(fetching(finished, pack, index))
                continue
            }
            val done = staging / "$index${DownloadStore.FILE_END}"
            // A finished file of unknown size is whole: it got its finished name only after its transfer ended well. With no bytes it was lost with the power.
            val held = files.metadataOrNull(done)?.size
            if (held != null && (if (file.sizeIsHint) held > 0 else held == file.bytes)) {
                finished += held
                onProgress(fetching(finished, pack, index))
                continue
            }
            // Delete a finished file of the wrong size: it is not the file we know, and the fetch below starts it again.
            files.delete(done, mustExist = false)
            val part = staging / "$index${DownloadStore.PART_END}"
            val validatorFile = staging / "$index.validator"
            // A file of unknown size cannot be told from a complete one by its length, so it is never continued: a cut one is fetched again whole.
            if (file.sizeIsHint) {
                files.delete(part, mustExist = false)
                files.delete(validatorFile, mustExist = false)
            }
            val retained = files.metadataOrNull(part)?.size ?: 0L
            // A stop after the final byte but before the rename needs only verification, not an unsatisfiable HTTP range.
            if (retained == file.bytes) {
                files.atomicMove(part, done)
                files.delete(validatorFile, mustExist = false)
                finished += file.bytes
                onProgress(fetching(finished, pack, index))
                continue
            }
            if (retained > file.bytes) {
                reject(file)
            }
            val validator = if (files.exists(validatorFile)) files.read(validatorFile) { readUtf8() }.takeIf(::isStrongEtag) else null
            // Weak tags and old Last-Modified sidecars cannot prove a byte range belongs to the same representation: request a whole file instead.
            val resumeFrom = if (validator != null) retained else 0L
            if (resumeFrom == 0L) files.delete(part, mustExist = false)
            val before = finished
            val result = fetcher.fetch(
                FetchRequest(
                    url = file.url,
                    target = part,
                    expectedBytes = file.bytes,
                    resumeFrom = resumeFrom,
                    ifRange = if (resumeFrom > 0) validator else null,
                    allowRedirects = pack.kind != AssetKind.Font && pack.kind != AssetKind.Background,
                    sizeIsHint = file.sizeIsHint,
                    onRetry = { onProgress(InstallProgress.TryingAgain(it)) },
                    onStart = { next -> if (next != null) files.writeAtomically(validatorFile, next) else files.delete(validatorFile, mustExist = false) },
                    onBytes = { bytes -> onProgress(fetching(before + bytes, pack, index)) },
                ),
            )
            // A size that is not the catalog's is already a file we do not know: no hash is needed to say so.
            if (!file.sizeIsHint && result.bytes != file.bytes) {
                reject(file)
            }
            files.atomicMove(part, done)
            files.delete(validatorFile, mustExist = false)
            finished += result.bytes
        }
    }

    private suspend fun check(pack: DownloadPack, staging: Path, reused: Set<Int>, onProgress: (InstallProgress) -> Unit) {
        for ((index, file) in pack.files.withIndex()) {
            coroutineContext.ensureActive()
            onProgress(InstallProgress.Checking(index + 1, pack.files.size))
            // A file without a hash was held by its size when it arrived (see fetchAll); only a hash needs reading the file again.
            if (index !in reused && file.sha256 != null && store.sha256Of(staging / "$index${DownloadStore.FILE_END}") != file.sha256) reject(file)
        }
        // The pack's own look at the content, before anything is placed (the final checks of the first run). The files are read whole: the checks work on lines.
        val content = pack.check ?: return
        val staged = pack.files.withIndex().map { (index, file) ->
            coroutineContext.ensureActive()
            val source = if (index in reused) store.pathOf(file) else staging / "$index${DownloadStore.FILE_END}"
            StagedFile(file.path, files.read(source) { readByteArray() })
        }
        content.verify(staged)
    }

    // The total of a pack with a file of unknown size is a guess: the bar never runs past its end.
    private fun fetching(done: Long, pack: DownloadPack, index: Int) = InstallProgress.Fetching(done, maxOf(done, pack.bytes), index + 1, pack.files.size)

    private fun reject(file: PackFile): Nothing {
        throw DownloadFailure.ChangedAtSource(file.path.substringAfterLast('/'))
    }

    private companion object {
        // A tenth more than the files need, for the folders and the moment between the check and the move.
        const val ROOM_MARGIN_DIVISOR = 10
    }
}
