package com.example.quran.core.download.transfer

import com.example.quran.core.contact.SupportContact
import com.example.quran.core.download.access.OriginCredential
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import okio.FileSystem
import okio.IOException
import okio.buffer

/**
 * The transfer, made by the Ktor client: one engine per platform (OkHttp on Android and desktop, Darwin on iOS), the same code above it.
 * The body is streamed in chunks straight into the file, so a recording of 100 MB never sits in memory. The providers are volunteers, so the
 * client says who it is and asks for one file at a time (the installer fetches in order).
 *
 * The password of a test build (the testing phase of the hosted files) is attached here and nowhere else: only to a request for our own origin, and such a request never follows a redirect, so the
 * header cannot be forwarded to another host.
 *
 * A server that answers a range request with 206 continues the partial file. A server that answers 200 sends all of it, and the partial
 * file is written again from the start: nothing is assumed (Project_Manag/Docs/Investigation/Downloads/transfer_Options.md).
 */
class KtorFileFetcher(
    private val files: FileSystem = FileSystem.SYSTEM,
    private val client: HttpClient = defaultClient(),
    /**
     * The value of an Authorization header for an address, or null for none: a test build answers with its password for the address of our own origin only ([OriginCredential.authorizationFor]),
     * a build without one passes nothing. A request that gets a header never follows a redirect.
     */
    private val authorize: suspend (url: String) -> String? = { null },
) : FileFetcher, AutoCloseable {
    private val directClient = lazy { client.config { followRedirects = false } }

    override fun close() {
        if (directClient.isInitialized()) directClient.value.close()
        client.close()
    }

    override suspend fun fetch(request: FetchRequest): FetchResult {
        var writing = false
        try {
            writing = true
            check(request.resumeFrom == 0L || files.metadataOrNull(request.target)?.size == request.resumeFrom) {
                "The retained file size differs from its transfer offset: target=${request.target}, offset=${request.resumeFrom}"
            }
            writing = false
            var result: FetchResult? = null
            val authorization = authorize(request.url)
            val transport = if (request.allowRedirects && authorization == null) client else directClient.value
            transport.prepareGet(request.url) {
                // Range offsets and catalogue hashes describe the original bytes, not a compressed representation chosen in transit.
                header(HttpHeaders.AcceptEncoding, "identity")
                if (authorization != null) header(HttpHeaders.Authorization, authorization)
                if (request.resumeFrom > 0) {
                    header(HttpHeaders.Range, "bytes=${request.resumeFrom}-")
                    request.ifRange?.let { header(HttpHeaders.IfRange, it) }
                }
            }.execute { response ->
                val status = response.status.value
                if (status != OK && status != PARTIAL_CONTENT) throw DownloadFailure.ServerSaid(status)
                val etag = response.headers[HttpHeaders.ETag]
                val resumed = request.checkedResume(status, response.headers[HttpHeaders.ContentRange], response.headers[HttpHeaders.ContentLength], response.headers[HttpHeaders.ContentEncoding], etag)
                // A conforming If-Range response can omit the ETag already supplied by us; retain it for another interruption.
                val validator = etag?.takeIf(::isStrongEtag) ?: if (resumed) request.ifRange else null
                val announced = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                val channel = response.bodyAsChannel()
                writing = true
                val sink = (if (resumed) files.appendingSink(request.target) else files.sink(request.target)).buffer()
                var total = if (resumed) request.resumeFrom else 0L
                sink.use {
                    // On a 200 restart, truncate old bytes before publishing the new validator; interruption must never pair a new ETag with the old prefix.
                    request.onStart(validator)
                    writing = false
                    val chunk = ByteArray(CHUNK_BYTES)
                    while (true) {
                        val count = channel.readAvailable(chunk, 0, chunk.size)
                        if (count < 0) break
                        check(count.toLong() <= request.limitBytes - total) {
                            "File response exceeds ${if (request.sizeIsHint) "the limit for a file of unknown size" else "catalogue size"}: url=${request.url}, received=${total + count}, limit=${request.limitBytes}"
                        }
                        writing = true
                        sink.write(chunk, 0, count)
                        writing = false
                        total += count
                        request.onBytes(total)
                    }
                    // Buffered writes can fail on close, too: that is a disk failure rather than a lost connection.
                    writing = true
                }
                writing = false
                // A file of unknown size is whole when something arrived and, if the server said how long it is, that much arrived.
                val whole = if (request.sizeIsHint) total > 0 && (announced == null || total == announced) else total == request.expectedBytes
                if (!whole) throw DownloadFailure.NoConnection(IllegalStateException("File response ended early: url=${request.url}, received=$total, expected=${request.expectedBytes}, announced=$announced"))
                result = FetchResult(total, resumed)
            }
            return checkNotNull(result) { "The transfer of ${request.url} ended without an answer" }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: DownloadFailure) {
            throw failure
        } catch (slow: HttpRequestTimeoutException) {
            throw DownloadFailure.TimedOut(slow)
        } catch (slow: ConnectTimeoutException) {
            throw DownloadFailure.TimedOut(slow)
        } catch (slow: SocketTimeoutException) {
            throw DownloadFailure.TimedOut(slow)
        } catch (io: IOException) {
            // Opening/checking/writing the target is the phone's disk; reading the response body is the connection.
            throw if (writing) DownloadFailure.Other(io) else DownloadFailure.NoConnection(io)
        } catch (other: Throwable) {
            throw DownloadFailure.Other(other)
        }
    }

    companion object {
        /** A managed platform engine keeps the same transfer identity/timeouts while selecting its network-specific sockets. */
        fun <T : HttpClientEngineConfig> using(factory: HttpClientEngineFactory<T>, authorize: suspend (url: String) -> String? = { null }, configure: HttpClientConfig<T>.() -> Unit): KtorFileFetcher =
            KtorFileFetcher(client = HttpClient(factory) { downloadOptions(); configure() }, authorize = authorize)

        private fun defaultClient(): HttpClient = HttpClient { downloadOptions() }

        private fun HttpClientConfig<*>.downloadOptions() {
            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
                socketTimeoutMillis = SILENCE_TIMEOUT_MILLIS
            }
            install(UserAgent) { agent = USER_AGENT }
        }

        private const val OK = 200
        private const val PARTIAL_CONTENT = 206
        private const val CHUNK_BYTES = 64 * 1024
        private const val CONNECT_TIMEOUT_MILLIS = 15_000L
        // The time the server may stay silent in the middle of a file. The whole transfer has no limit: a big file on a slow line is a good thing.
        private const val SILENCE_TIMEOUT_MILLIS = 30_000L
        // The address lets a provider write to us instead of blocking us (Project_Manag/Docs/Contact/contact_Plan.md).
        private const val USER_AGENT = "Tatmain (a Quran app; fetches only what the reader asks for; contact: ${SupportContact.EMAIL})"
    }
}
