package com.example.quran.audio.streaming

import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import com.example.quran.core.audio.streaming.StreamCatalogue
import okhttp3.Response
import java.io.IOException
import java.io.InputStream

/** The native player's actual network boundary: pinned address, strict range/length and current connection policy. */
@UnstableApi
internal class ProviderDataSource(private val catalogue: StreamCatalogue, private val connections: ProviderConnection) : BaseDataSource(true) {
    private var opened: ProviderConnection.Opened? = null
    private var input: InputStream? = null
    private var uri: Uri? = null
    private var remaining = 0L
    private var transferred = false

    override fun open(spec: DataSpec): Long {
        check(opened == null) { "A recording connection was opened twice without closing it" }
        // CacheDataSource may remember an old redirect; always reopen the app-pinned address through ProviderConnection.
        val source = catalogue.sourceForKey(spec.key)
        if (spec.key != source.cacheKey || spec.position !in 0 until source.bytes || spec.httpMethod != DataSpec.HTTP_METHOD_GET) {
            throw IOException("Recording request contradicts its pinned identity: url=${source.url}, key=${spec.key}, position=${spec.position}, bytes=${source.bytes}")
        }
        val count = if (spec.length == C.LENGTH_UNSET.toLong()) source.bytes - spec.position else spec.length
        if (count <= 0 || count > source.bytes - spec.position) throw IOException("Recording request exceeds its pinned length: ${source.url}, offset=${spec.position}, length=$count")
        transferInitializing(spec)
        val connection = connections.open(source, spec.position, count)
        opened = connection
        try {
            val response = connection.response
            checkResponse(response, spec.position, count, source.bytes)
            connection.requireRoute()
            if (Log.isLoggable("TatmainStream", Log.DEBUG)) Log.d("TatmainStream", "provider offset=${spec.position} bytes=$count host=${response.request.url.host}")
            uri = Uri.parse(response.request.url.toString())
            input = response.body.byteStream()
            remaining = count
            transferred = true
            transferStarted(spec)
            return count
        } catch (error: Exception) {
            close()
            throw error
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        checkNotNull(opened) { "Reading a recording without an open connection" }.requireRoute()
        val count = checkNotNull(input).read(buffer, offset, minOf(length.toLong(), remaining).toInt())
        if (count < 0) throw IOException("Recording ended with $remaining pinned bytes missing: $uri")
        remaining -= count
        bytesTransferred(count)
        return count
    }

    override fun getUri(): Uri? = uri
    override fun getResponseHeaders(): Map<String, List<String>> = opened?.response?.headers?.toMultimap() ?: emptyMap()

    override fun close() {
        try { opened?.response?.close() } finally {
            opened = null
            input = null
            uri = null
            remaining = 0
            if (transferred) { transferred = false; transferEnded() }
        }
    }

    private fun checkResponse(response: Response, position: Long, count: Long, total: Long) {
        val encoding = response.header("Content-Encoding")
        if (encoding != null && !encoding.equals("identity", ignoreCase = true)) throw IOException("Recording response changed its byte encoding: $encoding")
        val length = response.body.contentLength()
        if (response.code == 200 && position == 0L && length == total) return
        if (response.code == 404 || response.code == 410) throw NotAtSource("Recording is gone: HTTP=${response.code}, ${response.request.url}")
        val range = response.header("Content-Range")
        val match = range?.let { RANGE.matchEntire(it) }
        // Another length is another recording. Which words it holds is not known, so it is not played in the place of the one that was checked.
        val now = match?.groupValues?.get(3)?.toLongOrNull() ?: length.takeIf { response.code == 200 && it > 0 }
        if (now != null && now != total) throw NotAtSource("Recording was changed at its source: $now bytes, pinned $total, ${response.request.url}")
        if (response.code != 206 || match == null || match.groupValues[1].toLongOrNull() != position ||
            match.groupValues[2].toLongOrNull() != position + count - 1 || match.groupValues[3].toLongOrNull() != total || length != count) {
            throw IOException("Recording response differs from the pinned range: HTTP=${response.code}, range=$range, length=$length, expected=$position+${count}/$total")
        }
    }

    private companion object { val RANGE = Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+)") }
}
