package com.example.quran.core.audio.streaming

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.kinds.RecitationPacks
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import okio.ByteString.Companion.encodeUtf8

/**
 * A stream is an app-pinned original, never a URL supplied by a screen or discovered during playback. It is pinned by its address and its size:
 * [sha256] is null for the recordings of other providers, which may change them without telling us (Quran_Resources, `Project_Manag/Docs/Decisions/hash_Policy.md`).
 */
data class StreamSource(val url: String, val sha256: String?, val bytes: Long) {
    init {
        require(bytes > 0 && (sha256 == null || SHA256.matches(sha256))) { "Invalid streamed recording identity: $url, bytes=$bytes, sha256=$sha256" }
        require(permitted(url)) { "This source has no approved streaming route: $url" }
    }

    /** Address and size are always part of the key, so a recording that changed its size at the source is a new cache entry; a dash stands for a missing hash. */
    val cacheKey: String get() = "recitation:${sha256 ?: "-"}:$bytes:${url.encodeUtf8().sha256().hex()}"

    /** Providers hand out MP3. What we host ourselves is Opus in WebM. */
    val mimeType: String get() = if (url.endsWith(".webm")) "audio/webm" else "audio/mpeg"

    companion object {
        /** The few recordings we host ourselves, because no provider has them. Nothing else of our own host may be streamed. */
        private const val OURS = "https://assets.tatmain.javedab.com/recitation/"
        private val SHA256 = Regex("[a-f0-9]{64}")
        private val HOST = Regex("[a-z0-9.-]+")

        fun permitted(url: String): Boolean {
            if (!url.startsWith("https://")) return false
            val host = url.removePrefix("https://").substringBefore('/').lowercase()
            if (!HOST.matches(host)) return false
            return host == "cdn.islamic.network" || host == "mp3quran.net" || host.endsWith(".mp3quran.net") || host == "d1.islamhouse.com" || host == "d.quranenc.com" || url.startsWith(OURS)
        }
    }
}

/** Registered alongside the download catalogue; duplicate shared paths must retain the same original identity. */
class StreamCatalogue {
    private val registered = CompletableDeferred<Unit>()
    @Volatile private var files: Map<String, PackFile>? = null
    @Volatile private var addresses: Map<String, StreamSource> = emptyMap()
    @Volatile private var keys: Map<String, StreamSource> = emptyMap()

    // The readings of the translations stand apart, so registering the recitations again keeps them.
    @Volatile private var readings: Map<String, StreamSource> = emptyMap()
    @Volatile private var readingKeys: Map<String, StreamSource> = emptyMap()

    val ready: Boolean get() = files != null

    fun register(packs: List<DownloadPack>) {
        val next = linkedMapOf<String, PackFile>()
        for (pack in packs.filter { it.id.startsWith(RecitationPacks.ID_PREFIX) }) for (file in pack.files) {
            val before = next.put(file.path, file)
            require(before == null || same(before, file)) { "Conflicting stream identity at ${file.path}" }
        }
        require(next.isNotEmpty()) { "Cannot enable recitation streaming with an empty catalogue" }
        val previous = files
        require(previous == null || previous.keys == next.keys && previous.all { (path, file) -> same(file, next.getValue(path)) }) {
            "A running app cannot replace its pinned recitation streaming catalogue"
        }
        val byAddress = mutableMapOf<String, StreamSource>()
        for (file in next.values.filter { it.path.endsWith(".mp3") && StreamSource.permitted(it.url) }) {
            val source = StreamSource(file.url, file.sha256, file.bytes)
            val before = byAddress.put(file.url, source)
            require(before == null || before == source) { "Provider URL has conflicting pinned stream identities: ${file.url}" }
        }
        addresses = byAddress
        keys = addresses.values.associateBy { it.cacheKey }
        files = next
        registered.complete(Unit)
    }

    /** The files of a reading of a translation, once its list is read (core/audio/spoken). They are no recitation, so no list of recitations or downloads holds them. */
    fun add(sources: List<StreamSource>) {
        val added = sources.associateBy { it.url }
        for ((url, source) in added) require(addresses[url].let { it == null || it == source }) { "Provider URL has conflicting pinned stream identities: $url" }
        readings = readings + added
        readingKeys = readingKeys + sources.associateBy { it.cacheKey }
    }

    suspend fun awaitReady() = withTimeout(30_000) { registered.await() }

    fun file(path: String): PackFile = checkNotNull(files) { "The recitation streaming catalogue is not ready" }[path]
        ?: error("No pinned source for streamed recording path $path")

    fun source(path: String): StreamSource? {
        val file = file(path)
        check(file.path.endsWith(".mp3")) { "A timing response cannot be used as streamed audio: $path" }
        return if (StreamSource.permitted(file.url)) StreamSource(file.url, file.sha256, file.bytes) else null
    }

    fun sourceAt(url: String): StreamSource = addresses[url] ?: readings[url] ?: error("Playback requested an unregistered provider address: $url")
    fun sourceForKey(key: String?): StreamSource = keys[key] ?: readingKeys[key] ?: error("Playback requested an unregistered recording cache identity: $key")

    private fun same(a: PackFile, b: PackFile) = a.url == b.url && a.bytes == b.bytes && a.sha256 == b.sha256
}
