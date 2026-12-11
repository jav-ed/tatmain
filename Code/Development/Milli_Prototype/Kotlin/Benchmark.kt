package quran.milli

import com.example.quran.core.search.translation.TranslationSearch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import quran.profiling.allocatedBytes
import quran.profiling.resultFingerprint
import quran.profiling.summaries
import java.io.File

object PrototypeMain {
    @JvmStatic
    fun main(args: Array<String>) {
        try {
            when (args.firstOrNull()) {
                "export" -> { check(args.size == 3); Corpus(File(args[1])).export(File(args[2])) }
                "bench" -> { check(args.size == 2); runBlocking { benchmark(Json.parseToJsonElement(File(args[1]).readText()).jsonObject) } }
                else -> error("Expected export CORPUS OUTPUT or bench CONFIG")
            }
        } catch (failure: Throwable) {
            // Parser/protocol errors can contain source keys. Report class and locations, never their messages.
            System.err.println("Prototype failed: ${failure.javaClass.name}; phase is the last numeric report")
            failure.stackTrace.take(8).forEach { System.err.println("${it.className}.${it.methodName}:${it.lineNumber}") }
            kotlin.system.exitProcess(1)
        }
    }
}

private suspend fun benchmark(config: JsonObject) {
    val prepare = System.nanoTime()
    val corpus = Corpus(File(config.string("corpus")))
    val cases = corpus.cases()
    val backend = config.string("backend")
    val samples = config.getValue("samples").jsonPrimitive.int
    check(samples >= 3) { "At least three samples required" }
    emit(buildJsonObject { put("kind", "environment"); put("backend", backend); put("sources", corpus.sources.size)
        put("cases", cases.size); put("processors", Runtime.getRuntime().availableProcessors()); put("vm", System.getProperty("java.vm.name"))
        put("verified_parse_ms", (System.nanoTime() - prepare) / 1e6) })
    val engine = TranslationSearch(load = { corpus.translations.getValue(it) })
    val native = if (backend == "kotlin") null else Native(config, corpus)
    suspend fun search(case: Case): Answer = native?.search(case) ?: Answer(engine.search(corpus.sources.keys.toList(), case.key, 50))
    try {
        val start = System.nanoTime()
        search(cases.first())
        emit(buildJsonObject { put("kind", "first_query"); put("elapsed_ms", (System.nanoTime() - start) / 1e6)
            native?.let { put("native_open_ms", it.openMs) } })
        repeat(3) { for (case in cases) search(case) }
        native?.let { for (case in cases) it.validate(case) }
        emit(buildJsonObject { put("kind", "integrity"); put("validated_query_cases", if (native == null) 0 else cases.size)
            put("native_protocol", "compact JNI; separate diagnostic source/key/range verification") })
        val times = cases.associate { it.id to mutableListOf<Double>() }
        val core = cases.associate { it.id to mutableListOf<Double>() }
        val allocations = cases.associate { it.id to mutableListOf<Long>() }
        val answers = mutableMapOf<String, Answer>()
        repeat(samples) {
            for (case in cases) {
                val before = allocatedBytes()
                val tick = System.nanoTime()
                val answer = search(case)
                times.getValue(case.id).add((System.nanoTime() - tick) / 1e6)
                val after = allocatedBytes()
                if (before != null && after != null) allocations.getValue(case.id).add(after - before)
                answer.coreMs?.let { core.getValue(case.id).add(it) }
                answers[case.id] = answer
            }
        }
        for (case in cases) {
            val answer = answers.getValue(case.id)
            emit(buildJsonObject {
                put("kind", "case"); put("id", case.id); put("category", case.category); put("query_sha256", utf16Hash(case.key))
                summaries(times.getValue(case.id)).forEach { (name, value) -> put(name, JsonPrimitive(value as Number)) }
                put("median_jvm_allocated_bytes", allocations.getValue(case.id).sorted().let { JsonPrimitive(it[it.size / 2]) })
                if (core.getValue(case.id).isNotEmpty()) put("core_median_ms", core.getValue(case.id).sorted().let { it[(it.size - 1) / 2] })
                put("total", answer.result.total); put("fingerprint", resultFingerprint(answer.result))
                case.target?.let { target ->
                    put("target", target); put("target_in_top50", answer.result.hits.any { corpus.rowIds.getValue(Pair(it.source.id, it.ref)) == target })
                    answer.targetCandidate?.let { put("native_target_candidate", it) }
                }
                put("hits", buildJsonArray { answer.result.hits.forEach { hit ->
                    val row = corpus.rows[corpus.rowIds.getValue(Pair(hit.source.id, hit.ref))]
                    add(buildJsonObject { put("id", row.id); put("plain_sha256", corpus.plainHash(row)); put("ranges", buildJsonArray {
                        hit.ranges.forEach { range -> add(buildJsonArray { add(range.first); add(range.last + 1) }) }
                    }) })
                } })
            })
        }
        emit(buildJsonObject { put("kind", "memory"); put("process_rss_kib", rss("self")); put("process_peak_rss_kib", rss("self", "VmHWM:")) })
    } finally { native?.close() }
    emit(buildJsonObject { put("kind", "complete") })
}

private fun rss(pid: String, field: String = "VmRSS:"): Long = File("/proc/$pid/status").readLines().first { it.startsWith(field) }.split(Regex("\\s+"))[1].toLong()
private fun emit(value: JsonObject) = println(value.toString())
