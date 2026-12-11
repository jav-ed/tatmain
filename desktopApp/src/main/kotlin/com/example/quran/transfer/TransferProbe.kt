package com.example.quran.transfer

import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.KtorFileFetcher
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath
import java.net.URI

/** Development-only local hosting inspection: synthetic bytes or an explicitly selected original font copy. Never reads Quran text or a translation. */
fun main(args: Array<String>) = runBlocking {
    require(args.size == 4) { "Pass loopback URL, expected bytes, SHA-256 and a NEW output directory" }
    val (address, count, sha256, output) = args
    val uri = URI(address)
    require(uri.scheme == "http" && uri.host == "127.0.0.1" && uri.port in 1024..65535 && uri.userInfo == null && uri.query == null && uri.fragment == null) {
        "This probe only accepts explicit loopback HTTP, got $address; production HTTPS is not changed"
    }
    val bytes = count.toLong()
    require(sha256.matches(Regex("[a-f0-9]{64}")) && bytes in 2L..(2L * 1024 * 1024) &&
        (uri.path == "/objects/$sha256/probe.bin" || uri.path.matches(Regex("/objects/$sha256/[A-Za-z0-9-]+\\.ttf")))) {
        "Use a verified immutable synthetic/font publication of at most 2 MiB: $address, bytes=$bytes"
    }
    val files = FileSystem.SYSTEM
    val root = output.toPath()
    check(!files.exists(root)) { "Probe output must be new, refusing to overwrite $root" }
    files.createDirectories(root)
    val target = root / "transfer.bin"
    val client = HttpClient { install(HttpTimeout) { connectTimeoutMillis = 5_000; socketTimeoutMillis = 5_000 } }
    val fetcher = KtorFileFetcher(files, client)
    try {
        var validator: String? = null
        val interrupted = launch {
            fetcher.fetch(FetchRequest(address, target, bytes, onStart = { validator = it }, onBytes = { received ->
                if (received >= minOf(64 * 1024L, bytes / 4)) throw CancellationException("Deliberate local-transfer interruption after $received bytes")
            }))
        }
        interrupted.join()
        val retained = checkNotNull(files.metadata(target).size)
        check(interrupted.isCancelled && retained in 1 until bytes) { "Expected a retained partial: cancelled=${interrupted.isCancelled}, bytes=$retained" }
        val strongTag = checkNotNull(validator) { "The local server did not provide a strong ETag for safe continuation" }
        println("Interrupted: retained=$retained, validator=$strongTag")

        var lastQuarter = -1
        val resumed = fetcher.fetch(FetchRequest(address, target, bytes, resumeFrom = retained, ifRange = strongTag, onBytes = { received ->
            val quarter = (received * 4 / bytes).toInt()
            if (quarter != lastQuarter) { println("Progress: $received/$bytes bytes"); lastQuarter = quarter }
        }))
        check(resumed.resumed && resumed.bytes == bytes) { "The server did not continue the requested range: resumed=${resumed.resumed}, bytes=${resumed.bytes}" }
        fun verified() = files.source(target).use { source ->
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val buffer = okio.Buffer()
            while (source.read(buffer, 64 * 1024) != -1L) digest.update(buffer.readByteArray())
            digest.digest().joinToString("") { "%02x".format(it) } == sha256
        }
        check(verified()) { "Resumed bytes failed the expected SHA-256: $target" }
        println("Resumed: length and SHA-256 verified")

        // A stale If-Range must restart before its replacement validator is published, rather than append another representation.
        val prefix = files.read(target) { readByteArray(retained) }
        files.write(target) { write(prefix) }
        val restarted = fetcher.fetch(FetchRequest(address, target, bytes, resumeFrom = retained, ifRange = "\"deliberately-stale\"", onStart = {
            check(files.metadata(target).size == 0L) { "A full restart published its validator before truncating the old partial" }
        }))
        check(!restarted.resumed && verified()) { "The stale-validator restart failed length/hash verification" }
        println("Stale validator: full restart verified")

        val untouched = root / "must-not-change.bin"
        files.write(untouched) { write(byteArrayOf(0, 1, 2)) }
        try {
            fetcher.fetch(FetchRequest(address, untouched, bytes - 1))
            error("A response with the wrong expected size was accepted")
        } catch (failure: DownloadFailure.Other) {
            check(failure.cause is IllegalStateException && failure.message?.contains("Content-Length") == true) { "Unexpected rejection cause: $failure" }
            check(files.read(untouched) { readByteArray() }.contentEquals(byteArrayOf(0, 1, 2))) { "A rejected response changed its target" }
            println("Wrong expected size: rejected before writing (${failure.message})")
        }
        println("Transfer inspection complete; verified cached binary remains at $target")
    } finally {
        client.close()
    }
}
