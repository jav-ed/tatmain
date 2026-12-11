package quran.milli

import com.example.quran.core.search.translation.SearchText
import com.example.quran.core.search.translation.TranslationHit
import com.example.quran.core.search.translation.TranslationResults
import kotlinx.serialization.json.*
import java.io.File

data class Answer(val result: TranslationResults, val coreMs: Double? = null, val targetCandidate: Boolean? = null)

/** One JNI request returns bounded IDs and match offsets; published text never crosses into the native engine. */
class Native(config: JsonObject, private val corpus: Corpus) : AutoCloseable {
    private val bridge: JniBridge
    private val handle: Long
    val openMs: Double

    init {
        val started = System.nanoTime()
        val metadata = Json.parseToJsonElement(File(config.string("metadata")).readText()).jsonObject
        val stored = Json.parseToJsonElement(File(config.string("index"), "prototype.json").readText()).jsonObject
        check(stored.string("input_sha256") == metadata.string("data_sha256")) { "Native index and derived corpus differ" }
        check(stored.getValue("documents").jsonPrimitive.int == corpus.rows.size) { "Native index source count differs" }
        System.load(config.string("library"))
        bridge = JniBridge()
        handle = bridge.open(config.string("index"), config.string("backend"))
        check(handle > 0) { "Native engine returned an invalid handle" }
        openMs = (System.nanoTime() - started) / 1e6
    }

    fun validate(case: Case) {
        val line = bridge.search(handle, buildJsonObject { put("id", case.id); put("key", case.key); case.target?.let { put("target", it) } }.toString())
        val response = Json.parseToJsonElement(line).jsonObject
        check(response.string("id") == case.id) { "Native response query ID differs" }
        val total = response.getValue("total").jsonPrimitive.int
        val hits = response.getValue("hits").jsonArray.map { value ->
            val hit = value.jsonObject
            val row = corpus.rows[hit.getValue("id").jsonPrimitive.int]
            check(hit.string("plain_sha256") == corpus.plainHash(row)) { "Native source identity differs: id=${row.id}" }
            val original = corpus.original(row)
            val projection = SearchText.from(original)
            check(hit.string("key_sha256") == corpus.keyHash(row)) { "Native derived key identity differs: id=${row.id}" }
            check(hit.string("key_sha256") == bytesHash(projection.key.encodeToByteArray())) { "Native key and original offset projection differ: id=${row.id}" }
            val keyRanges = hit.getValue("key_ranges").jsonArray.map { it.jsonArray.map { n -> n.jsonPrimitive.int } }
            val ranges = project(projection, keyRanges, original.length)
            TranslationHit(row.ref, original, corpus.translations.getValue(row.source).info, ranges)
        }
        check(hits.size <= 50 && hits.size <= total) { "Native result limit/count contract violated" }
        check(quran.profiling.resultFingerprint(TranslationResults(total, hits)) == quran.profiling.resultFingerprint(search(case).result)) {
            "Compact JNI and verified diagnostic response differ: query=${case.id}"
        }
    }

    fun search(case: Case): Answer {
        val packed = bridge.searchCompact(handle, case.key, case.target?.toLong() ?: -1L)
        check(packed.size >= 4) { "Native compact header is truncated" }
        var at = 0
        fun next(): Long { check(at < packed.size) { "Native compact response is truncated" }; return packed[at++] }
        fun integer(): Int { val value = next(); check(value in 0..Int.MAX_VALUE.toLong()) { "Native integer outside range" }; return value.toInt() }
        val total = integer()
        val coreMs = next() / 1e6
        val target = next().let { check(it in -1L..1L) { "Invalid native target marker" }; if (it == -1L) null else it == 1L }
        val count = integer()
        check(count <= 50 && count <= total) { "Native result count violates limit" }
        val hits = List(count) {
            val row = corpus.rows[integer()]
            val bounds = List(integer()) { listOf(integer(), integer()) }
            check(bounds.isNotEmpty()) { "Native hit has no highlight ranges" }
            val original = corpus.original(row)
            val ranges = project(SearchText.from(original), bounds, original.length)
            TranslationHit(row.ref, original, corpus.translations.getValue(row.source).info, ranges)
        }
        check(at == packed.size) { "Native compact response has trailing fields" }
        return Answer(TranslationResults(total, hits), coreMs, target)
    }

    override fun close() {
        bridge.close(handle)
    }
}

class JniBridge {
    external fun open(path: String, mode: String): Long
    external fun search(handle: Long, request: String): String
    external fun searchCompact(handle: Long, key: String, target: Long): LongArray
    external fun close(handle: Long)
}

/** Inspect the production projection without changing its API. This diagnostic reflection is not a shipping binding. */
private fun project(projection: SearchText, bounds: List<List<Int>>, originalLength: Int): List<IntRange> {
    fun offsets(name: String) = SearchText::class.java.getDeclaredField(name).apply { isAccessible = true }.get(projection) as IntArray
    val starts = offsets("starts")
    val ends = offsets("ends")
    val joined = mutableListOf<IntRange>()
    val projected = bounds.map { range ->
        check(range.size == 2 && range[0] >= 0 && range[0] < range[1] && range[1] <= projection.key.length) { "Native range outside derived UTF16 key" }
        val first = starts[range[0]]
        val end = ends[range[1] - 1]
        check(first >= 0 && first < end && end <= originalLength) { "Projected range outside original source" }
        first until end
    }.sortedBy { it.first }
    for (range in projected) {
        val last = joined.lastOrNull()
        if (last != null && range.first <= last.last + 1) joined[joined.lastIndex] = last.first..maxOf(last.last, range.last)
        else joined.add(range)
    }
    return joined
}

fun JsonObject.string(name: String): String = getValue(name).jsonPrimitive.content
