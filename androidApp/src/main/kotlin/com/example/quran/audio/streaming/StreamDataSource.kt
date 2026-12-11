package com.example.quran.audio.streaming

import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.audio.streaming.StreamSource
import java.io.IOException

/** Commits a finished cache span before checking the complete original, including when the last read fills a range. */
@UnstableApi
internal class StreamDataSource(private val catalogue: StreamCatalogue, private val cache: RecitationCache) : DataSource {
    private val listeners = mutableListOf<TransferListener>()
    private var delegate: DataSource? = null
    private var source: StreamSource? = null
    private var remaining = 0L
    private var finished = false

    override fun addTransferListener(listener: TransferListener) { listeners += listener; delegate?.addTransferListener(listener) }

    override fun open(spec: DataSpec): Long {
        check(delegate == null) { "A recording cache reader was opened twice without closing it" }
        val pinned = catalogue.sourceAt(spec.uri.toString())
        if (spec.key != pinned.cacheKey || spec.position !in 0 until pinned.bytes) throw IOException("Stream/cache identity mismatch: ${spec.uri}, key=${spec.key}, position=${spec.position}")
        remaining = if (spec.length == C.LENGTH_UNSET.toLong()) pinned.bytes - spec.position else spec.length
        if (remaining <= 0 || remaining > pinned.bytes - spec.position) throw IOException("Stream range exceeds its original: ${spec.uri}, length=$remaining")
        source = pinned
        finished = false
        // A complete cache hit must pass SHA-256 before any cached audio reaches the decoder, including offline.
        cache.verify(pinned)
        if (Log.isLoggable(TRACE, Log.DEBUG)) Log.d(TRACE, "open position=${spec.position} bytes=$remaining completeCache=${cache.complete(pinned)}")
        val reader = cache.reader()
        listeners.forEach(reader::addTransferListener)
        delegate = reader
        try { reader.open(spec.buildUpon().setFlags(spec.flags or DataSpec.FLAG_ALLOW_CACHE_FRAGMENTATION).build()) } catch (error: Exception) { close(); throw error }
        return remaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (finished) return C.RESULT_END_OF_INPUT
        val count = checkNotNull(delegate) { "Reading a streamed recording before opening it" }.read(buffer, offset, minOf(remaining, length.toLong()).toInt())
        if (count == C.RESULT_END_OF_INPUT) throw IOException("Stream ended before its pinned range: ${source?.url}, remaining=$remaining")
        remaining -= count
        if (remaining == 0L) {
            // CacheDataSink publishes on close. Verify before returning the last bytes, not in an ignored cleanup callback.
            delegate?.close()
            finished = true
            cache.verify(checkNotNull(source))
        }
        return count
    }

    override fun getUri(): Uri? = delegate?.uri ?: source?.url?.let(Uri::parse)
    override fun getResponseHeaders(): Map<String, List<String>> = delegate?.responseHeaders ?: emptyMap()
    override fun close() {
        try { if (!finished) delegate?.close() } finally { delegate = null; source = null; remaining = 0; finished = false }
    }
    private companion object { const val TRACE = "TatmainStream" }
}
