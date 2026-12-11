package com.example.quran.core.download

import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.KtorFileFetcher
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The real transfer, against a small web server of the JDK on this machine: a whole file, a range that continues a file, an answer that is not a file,
 * and a server that is not there. The engine is OkHttp, the one Android and the desktop use. The iOS engine waits for a Mac.
 * New boundary cases benefit 9/10: rejecting an incorrect range before touching retained bytes and bounding an oversized body cannot be proved by compilation.
 */
class KtorFileFetcherTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val body = ByteArray(300_000) { (it * 7 % 251).toByte() }
    private val fontTargetCalls = AtomicInteger()
    private val authorizationSeen = AtomicReference<String?>()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/ranges") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            exchange.responseHeaders.add("ETag", "\"v1\"")
            if (range == null) {
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            } else {
                val from = range.removePrefix("bytes=").removeSuffix("-").toInt()
                exchange.responseHeaders.add("Content-Range", "bytes $from-${body.size - 1}/${body.size}")
                exchange.sendResponseHeaders(206, (body.size - from).toLong())
                exchange.responseBody.use { it.write(body, from, body.size - from) }
            }
        }
        createContext("/plain") { exchange ->
            // Like Tanzil: the whole file every time, whatever is asked.
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        createContext("/missing") { exchange -> exchange.sendResponseHeaders(404, -1) }
        createContext("/font-redirect") { exchange ->
            exchange.responseHeaders.add("Location", "/font-target")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        createContext("/font-target") { exchange ->
            fontTargetCalls.incrementAndGet()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        createContext("/shows-login") { exchange ->
            authorizationSeen.set(exchange.requestHeaders.getFirst("Authorization"))
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        createContext("/wrong-range") { exchange ->
            exchange.responseHeaders.add("ETag", "\"v1\"")
            exchange.responseHeaders.add("Content-Range", "bytes 0-${body.size - 1}/${body.size}")
            exchange.sendResponseHeaders(206, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        createContext("/oversize") { exchange ->
            // Chunked: no Content-Length can protect the file, so the streaming bound must do it.
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.use { it.write(body); it.write(1) }
        }
        start()
    }
    private val base = "http://127.0.0.1:${server.address.port}"
    private val fetcher = KtorFileFetcher(files)

    @AfterTest
    fun cleanUp() {
        fetcher.close()
        server.stop(0)
        files.deleteRecursively(root, mustExist = false)
    }

    @Test
    fun aSelfHostedFontRequestDoesNotFollowAnyRedirect() = runBlocking {
        // 9/10: our service must never silently send a font request to Google or another external host.
        val target = root / "font.bin"
        val failure = assertFailsWith<DownloadFailure.ServerSaid> {
            fetcher.fetch(FetchRequest("$base/font-redirect", target, body.size.toLong(), allowRedirects = false))
        }
        assertEquals(302, failure.code)
        assertEquals(0, fontTargetCalls.get())
        assertTrue(!files.exists(target))
    }

    @Test
    fun aRequestThatCarriesALoginSendsItAndNeverFollowsARedirect() = runBlocking {
        // 9/10: the test password must reach our own origin and nothing else, so with a login a redirect is an error, not a second request.
        val withLogin = KtorFileFetcher(files, authorize = { "Basic dGVzdA==" })
        try {
            withLogin.fetch(FetchRequest("$base/shows-login", root / "login.bin", body.size.toLong()))
            assertEquals("Basic dGVzdA==", authorizationSeen.get())
            val failure = assertFailsWith<DownloadFailure.ServerSaid> { withLogin.fetch(FetchRequest("$base/font-redirect", root / "redirected.bin", body.size.toLong())) }
            assertEquals(302, failure.code)
            assertEquals(0, fontTargetCalls.get())
        } finally {
            withLogin.close()
        }
    }

    @Test
    fun aRequestWithoutALoginSendsNoAuthorizationHeader() = runBlocking {
        authorizationSeen.set("not touched")
        fetcher.fetch(FetchRequest("$base/shows-login", root / "plain.bin", body.size.toLong()))
        assertEquals(null, authorizationSeen.get())
    }

    @Test
    fun aWholeFileIsStreamedIntoItsPlaceAndTheProgressCountsUp() {
        val target = root / "whole.bin"
        val seen = mutableListOf<Long>()
        val result = runBlocking { fetcher.fetch(FetchRequest("$base/ranges", target, body.size.toLong(), onBytes = { seen += it })) }
        assertEquals(body.size.toLong(), result.bytes)
        assertEquals(false, result.resumed)
        assertContentEquals(body, files.read(target) { readByteArray() })
        assertEquals(body.size.toLong(), seen.last())
        assertTrue(seen.zipWithNext().all { (a, b) -> b > a }, "the progress only goes up")
    }

    @Test
    fun aRangeContinuesTheFileFromItsByteAndTheServersValidatorIsReported() {
        val target = root / "part.bin"
        files.write(target) { write(body, 0, 100_000) }
        var validator: String? = null
        val result = runBlocking { fetcher.fetch(FetchRequest("$base/ranges", target, body.size.toLong(), resumeFrom = 100_000, ifRange = "\"v1\"", onStart = { validator = it })) }
        assertEquals(true, result.resumed)
        assertEquals(body.size.toLong(), result.bytes)
        assertEquals("\"v1\"", validator)
        assertContentEquals(body, files.read(target) { readByteArray() })
    }

    @Test
    fun aServerThatSendsAllAgainReplacesThePartialFile() {
        val target = root / "again.bin"
        files.write(target) { write(ByteArray(50_000) { 9 }) }
        var sizeWhenValidatorIsPublished: Long? = null
        val result = runBlocking { fetcher.fetch(FetchRequest("$base/plain", target, body.size.toLong(), resumeFrom = 50_000, ifRange = "\"v1\"", onStart = { sizeWhenValidatorIsPublished = files.metadata(target).size })) }
        assertEquals(false, result.resumed)
        // Closing here must never leave a new validator beside the previous response's retained prefix.
        assertEquals(0L, sizeWhenValidatorIsPublished)
        assertContentEquals(body, files.read(target) { readByteArray() })
    }

    @Test
    fun anAnswerThatIsNotAFileIsSaidWithItsNumber() {
        val failure = assertFailsWith<DownloadFailure.ServerSaid> { runBlocking { fetcher.fetch(FetchRequest("$base/missing", root / "x.bin", 1)) } }
        assertEquals(404, failure.code)
    }

    @Test
    fun aServerThatIsNotThereIsNoConnection() {
        val closed = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { it.start() }
        val address = "http://127.0.0.1:${closed.address.port}/gone"
        closed.stop(0)
        val failure = assertFailsWith<DownloadFailure> { runBlocking { fetcher.fetch(FetchRequest(address, root / "y.bin", 1)) } }
        assertNotNull(failure.cause)
        assertTrue(failure is DownloadFailure.NoConnection, "was $failure")
    }

    @Test
    fun anIncorrectPartialResponseDoesNotTouchTheRetainedFile() {
        val target = root / "retained.bin"
        val retained = body.copyOfRange(0, 100_000)
        files.write(target) { write(retained) }
        val failure = assertFailsWith<DownloadFailure.Other> {
            runBlocking { fetcher.fetch(FetchRequest("$base/wrong-range", target, body.size.toLong(), resumeFrom = retained.size.toLong(), ifRange = "\"v1\"")) }
        }
        assertTrue(failure.message!!.contains("Content-Range"))
        assertContentEquals(retained, files.read(target) { readByteArray() })
    }

    @Test
    fun aFileOfUnknownSizeIsTakenWhateverItsLengthWithinTheLimit() {
        val target = root / "unknown.bin"
        // The guess is far from the real length, like the size of a file that a script makes on request.
        val result = runBlocking { fetcher.fetch(FetchRequest("$base/plain", target, body.size.toLong() / 2, sizeIsHint = true)) }
        assertEquals(body.size.toLong(), result.bytes)
        assertContentEquals(body, files.read(target) { readByteArray() })
    }

    @Test
    fun aFileOfUnknownSizeStillCannotGrowWithoutAnEnd() {
        val target = root / "endless.bin"
        val guess = body.size.toLong() / 16
        assertFailsWith<DownloadFailure.Other> { runBlocking { fetcher.fetch(FetchRequest("$base/oversize", target, guess, sizeIsHint = true)) } }
        assertTrue((files.metadata(target).size ?: 0) <= guess * 8, "the answer is stopped at the limit")
    }

    @Test
    fun aFileOfUnknownSizeCannotBeContinued() {
        assertFailsWith<IllegalArgumentException> { FetchRequest("$base/ranges", root / "x.bin", 1000, resumeFrom = 10, ifRange = "\"v1\"", sizeIsHint = true) }
    }

    @Test
    fun aChunkedBodyCannotGrowPastTheCatalogueSize() {
        val target = root / "bounded.bin"
        assertFailsWith<DownloadFailure.Other> {
            runBlocking { fetcher.fetch(FetchRequest("$base/oversize", target, body.size.toLong())) }
        }
        assertTrue((files.metadata(target).size ?: 0) <= body.size)
    }
}
