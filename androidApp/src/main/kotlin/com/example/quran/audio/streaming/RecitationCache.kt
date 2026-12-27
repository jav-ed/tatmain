package com.example.quran.audio.streaming

import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.language.words.PlayerQueueText
import java.io.IOException
import java.security.MessageDigest

/** One temporary native cache per process. Disk initialization and verification happen on Media3's loader thread. */
@UnstableApi
internal class RecitationCache(context: Context, private val upstream: DataSource.Factory) {
    private val app = context.applicationContext
    private val cache by lazy {
        SimpleCache(listeningCacheFolder(app), LeastRecentlyUsedCacheEvictor(MAX_BYTES), StandaloneDatabaseProvider(app))
    }

    fun reader(): CacheDataSource = CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(upstream)
        .setCacheWriteDataSinkFactory(CacheDataSink.Factory().setCache(cache).setFragmentSize(FRAGMENT_BYTES)).createDataSource()

    /** Removes every recording kept for listening. One being played keeps the part it already holds; a missing part is fetched again. */
    fun clear() {
        cache.keys.toList().forEach(cache::removeResource)
    }

    fun complete(source: StreamSource): Boolean = cache.isCached(source.cacheKey, 0, source.bytes)

    /** Every complete reuse is checked again; a stale in-memory success must not hide an edited or replaced cache file. */
    fun verify(source: StreamSource) {
        if (!complete(source)) return
        val reader = CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(null).createDataSource()
        // A recording of another provider has no hash: it is held by its size alone.
        val digest = source.sha256?.let { MessageDigest.getInstance("SHA-256") }
        var received = 0L
        try {
            reader.open(DataSpec.Builder().setUri(source.url).setKey(source.cacheKey).setLength(source.bytes).build())
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = reader.read(buffer, 0, buffer.size)
                if (count == C.RESULT_END_OF_INPUT) break
                received += count
                if (received > source.bytes) throw IOException("Cached recording exceeds its pinned size: ${source.url}")
                digest?.update(buffer, 0, count)
            }
            val hash = digest?.digest()?.joinToString("") { "%02x".format(it) }
            if (received != source.bytes || hash != source.sha256) {
                throw StreamFailure(PlayerQueueText.temporaryUnverified, "Cached recording integrity failed: ${source.url}, expected=${source.bytes}/${source.sha256}, received=$received/$hash")
            }
            if (Log.isLoggable("TatmainStream", Log.DEBUG)) Log.d("TatmainStream", "cache_verified bytes=$received")
        } catch (error: Exception) {
            cache.removeResource(source.cacheKey)
            throw error
        } finally { reader.close() }
    }

    private companion object {
        const val MAX_BYTES = 256L * 1024 * 1024
        const val FRAGMENT_BYTES = 2L * 1024 * 1024
    }
}
