package com.example.quran.core.download.brotli

import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.HINT_LIMIT_FACTOR
import java.net.URI
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.ByteString
import okio.FileSystem
import okio.Path
import org.brotli.dec.BrotliInputStream

/**
 * One owner per private asset directory. Compressed bytes are ordinary files for the existing
 * identity-only transport. Authentication, decoding and installation all happen off the UI thread.
 */
internal class BrotliDelivery(
    private val fetcher: PolicyFileFetcher,
    private val directory: Path,
    private val baseUrl: String,
    private val scope: String,
    publicKeyDer: ByteArray,
    private val maxBytes: Long,
) {
    private val trustedKey = publicKeyDer.copyOf()
    private val files = FileSystem.SYSTEM
    private val lock = Mutex()

    init {
        val uri = URI(baseUrl)
        require(uri.scheme == "https" && uri.host != null && uri.userInfo == null &&
            uri.query == null && uri.fragment == null && uri.rawPath == "/$scope/" &&
            scope.matches(Regex("[a-z0-9-]+(/[a-z0-9-]+)*"))) { "Invalid Brotli origin or scope: $baseUrl, $scope" }
        require(maxBytes in 1..8_388_608L) { "Invalid small asset limit: $maxBytes" }
    }

    /** One authenticated response serves a single selection or a whole batch of downloads. */
    fun interface Batch {
        suspend fun install(name: String, validate: (ByteString) -> Unit): Path
    }

    suspend fun open(): Batch = withContext(Dispatchers.IO) {
        val data = download("brotli.json", BrotliCatalogue.MAX_CATALOGUE.toLong(), exact = false)
        val catalogue = BrotliCatalogue.verify(data.toByteArray(), scope, trustedKey)
        Batch { name, validate -> install(catalogue, name, validate) }
    }

    /**
     * The caller selects the expected file and checks its domain contract (recording, revision,
     * timing order, etc.) before the atomic rename. Failure leaves the previous copy untouched.
     */
    private suspend fun install(
        catalogue: BrotliCatalogue, name: String, validate: (ByteString) -> Unit,
    ): Path = withContext(Dispatchers.IO) {
        lock.withLock {
            val entry = catalogue.asset(name)
            require(entry.encoded.bytes <= maxBytes && entry.decoded.bytes <= maxBytes) {
                "Brotli asset $name exceeds the $maxBytes byte limit"
            }
            val target = directory / name
            if (files.metadataOrNull(target)?.size == entry.decoded.bytes) {
                val cached = read(target, entry.decoded.bytes)
                if (cached.sha256().hex() == entry.decoded.sha256) {
                    validate(cached)
                    return@withLock target
                }
            }

            val compressed = download("$name.br", entry.encoded.bytes, exact = true)
            check(compressed.sha256().hex() == entry.encoded.sha256) { "Encoded SHA-256 mismatch for $name" }
            val decoded = decode(entry, compressed)
            validate(decoded)
            val staging = directory / ".${UUID.randomUUID()}.decoded"
            try {
                files.write(staging, mustCreate = true) { write(decoded) }
                ensureActive()
                files.atomicMove(staging, target)
            } finally {
                files.delete(staging, mustExist = false)
            }
            target
        }
    }

    private suspend fun download(name: String, limit: Long, exact: Boolean): ByteString {
        files.createDirectories(directory)
        val part = directory / ".${UUID.randomUUID()}.transfer"
        try {
            // Unknown sizes use the transport's bounded hint. The catalogue also has a strict local cap.
            val request = FetchRequest(baseUrl + name, part, if (exact) limit else limit / HINT_LIMIT_FACTOR,
                allowRedirects = false, sizeIsHint = !exact)
            val received = fetcher.fetch(request).bytes
            check(received in 1..limit && (!exact || received == limit)) {
                "Unexpected transfer size for $name: received=$received, limit=$limit, exact=$exact"
            }
            return read(part, received)
        } finally {
            files.delete(part, mustExist = false)
        }
    }

    private fun read(path: Path, size: Long): ByteString = files.read(path) {
        readByteString(size).also { check(exhausted()) { "Extra bytes in $path after $size bytes" } }
    }

    private fun decode(entry: BrotliCatalogue.Asset, compressed: ByteString): ByteString {
        val expected = entry.decoded.bytes
        val output = okio.Buffer()
        // Bulk reads only. Read one extra byte at the boundary to reject expansion beyond the signed length.
        BrotliInputStream(compressed.toByteArray().inputStream()).use { input ->
            val block = ByteArray(8192)
            while (true) {
                val count = input.read(block, 0, minOf(block.size.toLong(), expected - output.size + 1).toInt())
                if (count < 0) break
                check(count > 0 && output.size + count <= expected) {
                    "Brotli output exceeds $expected bytes for ${entry.file} or decoder made no progress"
                }
                output.write(block, 0, count)
            }
        }
        check(output.size == expected) { "Brotli output for ${entry.file} has ${output.size} bytes, expected $expected" }
        return output.readByteString().also {
            check(it.sha256().hex() == entry.decoded.sha256) { "Decoded SHA-256 mismatch for ${entry.file}" }
        }
    }
}
