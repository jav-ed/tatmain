package com.example.quran.core.audio.streaming

import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.transfer.DownloadFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlin.concurrent.Volatile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path.Companion.toPath

/** Only small, fully verified original timing responses enter memory; no audio is installed here. */
class StreamTimings(root: String, private val fetcher: FileFetcher) {
    private val folder = root.toPath().resolve("recitation-times")
    private val lock = Mutex()
    @Volatile private var policy: DownloadPolicy? = null

    fun configure(value: DownloadPolicy) { policy = value }

    suspend fun read(file: PackFile): String = withContext(Dispatchers.IO) {
        lock.withLock {
            require(file.bytes in 1..MAX_FILE_BYTES) { "Stream timing response is outside the 4 MiB bound: ${file.path}, bytes=${file.bytes}" }
            val fs = FileSystem.SYSTEM
            fs.createDirectories(folder)
            val target = folder.resolve("${nameOf(file)}.json")
            if (fs.exists(target)) return@withLock try { verified(target, file) } catch (error: Exception) {
                fs.delete(target)
                throw error // Surface corruption now; only a later explicit Play may fetch this exact identity again.
            }
            // Incomplete metadata is never parsed or reused as complete. A retry starts this bounded small request afresh.
            val partial = folder.resolve("${nameOf(file)}.part")
            val gate = checkNotNull(policy) { "Stream timing preparation has no loaded network policy" }
            try {
                PolicyFileFetcher(fetcher, gate).fetch(FetchRequest(file.url, partial, file.bytes))
                val result = verified(partial, file)
                fs.list(folder).filter { it.name.endsWith(".json") && it != target }.let { previous ->
                    var held = previous.sumOf { fs.metadata(it).size ?: error("Cached timing response has no size: $it") }
                    // Stable order bounds this disposable cache without persisting a second asset database.
                    for (path in previous.sorted()) {
                        if (held + file.bytes <= MAX_CACHE_BYTES) break
                        held -= checkNotNull(fs.metadata(path).size)
                        fs.delete(path)
                    }
                }
                fs.atomicMove(partial, target)
                result
            } finally {
                fs.delete(partial, mustExist = false)
            }
        }
    }

    private fun verified(path: okio.Path, file: PackFile): String {
        if (FileSystem.SYSTEM.metadata(path).size != file.bytes) throw DownloadFailure.ChangedAtSource(file.path)
        val bytes = FileSystem.SYSTEM.read(path) {
            val result = readByteArray(file.bytes)
            if (!exhausted()) throw DownloadFailure.ChangedAtSource(file.path)
            result
        }
        // A response of another provider has no hash: its size (checked above) and the parse of the timings that follows are its check.
        if (bytes.size.toLong() != file.bytes || (file.sha256 != null && bytes.toByteString().sha256().hex() != file.sha256)) throw DownloadFailure.ChangedAtSource(file.path)
        return bytes.decodeToString(throwOnInvalidSequence = true)
    }

    /** The cache name of a response: its hash when the catalogue has one, else the hash of its address and size, so a changed size is another file. */
    private fun nameOf(file: PackFile): String = file.sha256 ?: "u" + "${file.url}|${file.bytes}".encodeUtf8().sha256().hex()

    private companion object {
        const val MAX_FILE_BYTES = 4L * 1024 * 1024
        const val MAX_CACHE_BYTES = 8L * 1024 * 1024
    }
}
