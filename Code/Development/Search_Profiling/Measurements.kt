package quran.profiling

import java.io.File
import java.security.MessageDigest
import kotlin.math.ceil

/** Reports numbers and source/reference identities only; imported text and query strings never leave the process. */
fun report(kind: String, values: Map<String, Any?>) {
    fun value(item: Any?): String = when (item) {
        null -> "null"
        is Number, is Boolean -> item.toString()
        else -> "\"${item.toString().replace("\\", "\\\\").replace("\"", "\\\"")}\""
    }
    println((mapOf("kind" to kind) + values).entries.joinToString(",", "{", "}") { "\"${it.key}\":${value(it.value)}" })
}

/** Android counters are process-wide; HotSpot counters sum allocations across live threads. Neither is retained memory. */
fun allocatedBytes(): Long? = if (System.getProperty("java.vm.name").contains("Dalvik")) {
    val debug = Class.forName("android.os.Debug")
    (debug.getMethod("getRuntimeStat", String::class.java).invoke(null, "art.gc.bytes-allocated") as String).toLong()
} else {
    val factory = Class.forName("java.lang.management.ManagementFactory")
    val bean = factory.getMethod("getThreadMXBean").invoke(null)
    val api = Class.forName("com.sun.management.ThreadMXBean")
    api.getMethod("setThreadAllocatedMemoryEnabled", Boolean::class.javaPrimitiveType).invoke(bean, true)
    val ids = factory.getMethod("getThreadMXBean").returnType.getMethod("getAllThreadIds").invoke(bean) as LongArray
    val counts = api.getMethod("getThreadAllocatedBytes", LongArray::class.java).invoke(bean, ids) as LongArray
    counts.filter { it >= 0 }.sum()
}

fun summaries(samples: List<Double>): Map<String, Any> {
    val ordered = samples.sorted()
    fun percentile(p: Double) = ordered[(ceil(ordered.size * p).toInt() - 1).coerceAtLeast(0)]
    return mapOf("samples" to samples.size, "median_ms" to percentile(0.5), "p95_ms" to percentile(0.95), "max_ms" to ordered.last())
}

var blackhole = 0L

suspend fun measure(name: String, samples: Int, warmups: Int = 3, action: suspend () -> Unit) {
    repeat(warmups) { action() }
    val times = mutableListOf<Double>()
    val allocations = mutableListOf<Double>()
    repeat(samples) {
        val before = allocatedBytes()
        val started = System.nanoTime()
        action()
        times.add((System.nanoTime() - started) / 1e6)
        val after = allocatedBytes()
        if (before != null && after != null) allocations.add((after - before).toDouble())
    }
    report("measurement", mapOf("name" to name) + summaries(times) + mapOf("median_allocated_bytes" to allocations.sorted().let { it.getOrNull(it.size / 2) }))
}

data class Source(val path: File, val hash: String) {
    /** Mirrors verified on-disk loading: read, SHA-256, strict UTF-8. The production parser consumes the result unchanged. */
    fun read(): String {
        val bytes = path.readBytes()
        val found = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        check(found == hash) { "Profiling source checksum mismatch: ${path.name}" }
        return bytes.decodeToString(throwOnInvalidSequence = true)
    }
}

object ProfileMain {
    @JvmStatic
    fun main(args: Array<String>) {
        try {
            require(args.size == 2) { "Expected corpus directory and sample count" }
            val root = File(args[0])
            val sources = File(root, "inputs.tsv").readLines().associate { line ->
                val fields = line.split('\t')
                check(fields.size == 3) { "Malformed profiling input descriptor" }
                fields[0] to Source(File(root, fields[1]), fields[2])
            }
            report("environment", mapOf("vm" to System.getProperty("java.vm.name"), "version" to System.getProperty("java.version"), "processors" to Runtime.getRuntime().availableProcessors()))
            kotlinx.coroutines.runBlocking {
                translationProfile(sources, args[1].toInt())
                arabicProfile(sources)
            }
            report("complete", mapOf("blackhole" to blackhole))
        } catch (failure: Throwable) {
            // Never print parser exceptions or stack traces: a future parser could include imported content in its message.
            System.err.println("Profiling failed: ${failure.javaClass.name}; phase is the last numeric report. No imported text logged.")
            failure.stackTrace.take(6).forEach { System.err.println("${it.className}.${it.methodName}:${it.lineNumber}") }
            kotlin.system.exitProcess(1)
        }
    }
}
