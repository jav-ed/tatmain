package quran.profiling

import com.example.quran.core.data.TranslationParser
import com.example.quran.core.search.translation.TranslationIndex
import com.example.quran.core.search.translation.TranslationSearch
import com.example.quran.core.search.translation.translationSearchWords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Isolates parsing, indexing and scanning, then exercises the unchanged LRU with a verified disk loader. */
suspend fun translationProfile(sources: Map<String, Source>, samples: Int) {
    val ids = sources.keys.filter { !it.startsWith("arabic-") }
    val source = sources.getValue(ids.first())
    measure("translation.process_first_source", 1, 0) {
        val engine = TranslationSearch(load = { id -> withContext(Dispatchers.Default) { TranslationParser.parse(id, sources.getValue(id).read()) } })
        blackhole += engine.search(listOf(ids.first()), "mercy", 50).total
    }
    val raw = source.read()
    val translation = TranslationParser.parse(ids.first(), raw)
    report("corpus", mapOf("name" to ids.first(), "bytes" to source.path.length(), "ayahs" to translation.passages.ayahCount))
    measure("translation.verified_read.one", samples) { blackhole += source.read().length }
    measure("translation.parse.one", samples) { blackhole += TranslationParser.parse(ids.first(), raw).passages.ayahCount }
    measure("translation.index.one", samples) { blackhole += TranslationIndex.create(translation).characters }
    val index = TranslationIndex.create(translation)
    report("index", mapOf("source" to ids.first(), "retained_characters" to index.characters))
    // Ordinary user-query words, not quoted passages. Case identities are logged, never query strings or results.
    val queries = listOf("mercy", "patient", "qzxvvzznomatch", "mercy patient")
    queries.forEachIndexed { at, query ->
        val words = translationSearchWords(query)
        measure("translation.scan.one.case$at", samples) { blackhole += index.search(words, 50).total }
    }
    for (count in listOf(1, 3, ids.size).distinct()) {
        val selected = ids.take(count)
        var loads = 0
        var loadNanos = 0L
        suspend fun load(id: String) = withContext(Dispatchers.Default) {
            val start = System.nanoTime()
            val found = TranslationParser.parse(id, sources.getValue(id).read())
            loads++
            loadNanos += System.nanoTime() - start
            found
        }
        val fresh = TranslationSearch(::load)
        measure("translation.end_to_end.$count.first_engine", 1, 0) { blackhole += fresh.search(selected, queries[0], 50).total }
        report("loader", mapOf("name" to "$count.first_engine", "loads" to loads, "loader_ms" to loadNanos / 1e6))
        loads = 0
        loadNanos = 0
        var next = 0
        // A different request each time prevents measuring an answer cache; production keeps only source indices.
        measure("translation.end_to_end.$count.repeat", samples, 0) {
            blackhole += fresh.search(selected, queries[next++ % queries.size], 50).total
        }
        report("loader", mapOf("name" to "$count.repeat", "queries" to samples, "loads" to loads, "loader_ms" to loadNanos / 1e6))
        reportCache("$count.repeat", fresh)
        queries.forEachIndexed { at, query ->
            val result = fresh.search(selected, query, 50)
            report("result_fingerprint", mapOf("name" to "$count.case$at", "total" to result.total, "sha256" to resultFingerprint(result)))
        }
    }
    // Control for disk/parser cost: the view model can already hold these source objects for reading.
    val loaded = ids.associateWith { TranslationParser.parse(it, sources.getValue(it).read()) }
    loaded.forEach { (id, text) -> report("index_size", mapOf("source" to id, "characters" to TranslationIndex.create(text).characters)) }
    var requests = 0
    val engine = TranslationSearch(load = { id -> requests++; loaded.getValue(id) })
    engine.search(ids, queries[0], 50)
    requests = 0
    var next = 0
    measure("translation.end_to_end.${ids.size}.preloaded_text", samples, 0) {
        blackhole += engine.search(ids, queries[next++ % queries.size], 50).total
    }
    report("loader", mapOf("name" to "${ids.size}.preloaded_text", "queries" to samples, "loads" to requests))
    reportCache("${ids.size}.preloaded_text", engine)
    translationEquivalence(loaded)
}

/** Inspect both source versions without adding a diagnostics API to the app or estimating object/RSS overhead. */
private fun reportCache(name: String, engine: TranslationSearch) {
    val field = engine.javaClass.getDeclaredField("cached").apply { isAccessible = true }
    val entries = field.get(engine) as Map<*, *>
    val characters = entries.values.sumOf { (it as TranslationIndex).characters }
    report("cache", mapOf("name" to name, "sources" to entries.size, "characters" to characters))
}
