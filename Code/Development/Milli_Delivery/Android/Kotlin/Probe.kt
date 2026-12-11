package quran.delivery

import android.app.Instrumentation
import android.net.ConnectivityManager
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.system.Os
import android.system.OsConstants
import com.example.quran.core.search.translation.TranslationSearch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import quran.milli.*
import quran.profiling.resultFingerprint
import java.io.File

/** Component proof in an installed APK's UID, with no product screen and no native payload in the APK. */
class Probe : Instrumentation() {
    private lateinit var arguments: Bundle
    private var phase = "start"
    override fun onCreate(arguments: Bundle) { super.onCreate(arguments); this.arguments = arguments; start() }

    override fun onStart() {
        try {
            val result = runBlocking { execute() }
            finish(-1, Bundle().apply { putString("proof", result.toString()) })
        } catch (failure: Throwable) {
            // Parser/JNI exception messages may contain source material; record locations and phase only.
            val result = buildJsonObject {
                put("ok", false); put("phase", phase); put("class", failure.javaClass.name)
                if (failure is PackFailure) put("code", failure.code)
                put("locations", failure.stackTrace.take(8).joinToString(";") { "${it.className}.${it.methodName}:${it.lineNumber}" })
            }
            finish(0, Bundle().apply { putString("proof", result.toString()) })
        }
    }

    private suspend fun execute(): JsonObject {
        val context = targetContext
        val packs = Packs(context)
        val action = arguments.getString("action") ?: error("Explicit action required")
        val details = buildJsonObject {
            phase = action
            when (action) {
                "missing" -> {
                    check(packs.selection == "kotlin" && !packs.active.exists())
                    try { packs.selectNative(); error("Missing module was accepted") }
                    catch (failure: PackFailure) { check(failure.code == "MISSING"); put("rejected", failure.code) }
                    check(packs.selection == "kotlin"); put("cases", search(packs, "kotlin"))
                }
                "environment" -> put("active_network", context.getSystemService(ConnectivityManager::class.java).activeNetwork != null)
                "credential-check" -> {
                    val value = File(context.filesDir, "preview-authorization").readText()
                    check(value.length in 7..1024 && value.startsWith("Basic ") && value.none { it == '\r' || it == '\n' })
                    put("credential_present", true)
                }
                "credential-clear" -> {
                    check(File(context.filesDir, "preview-authorization").delete())
                    put("credential_removed", true)
                }
                "storage" -> {
                    check(packs.active.isDirectory)
                    put("allocated_bytes", packs.active.walkTopDown().sumOf { Os.lstat(it.absolutePath).st_blocks * 512L })
                }
                "provider-reject" -> {
                    try {
                        context.contentResolver.openOutputStream(Uri.parse("content://${context.packageName}.validation/auth"), "w")?.close()
                        error("Non-shell caller wrote the private validation input")
                    } catch (_: SecurityException) { put("non_shell_write_rejected", true) }
                }
                "reject" -> {
                    check(!packs.active.exists())
                    try { packs.install(arguments.getString("url")!!); error("Corrupt module was accepted") }
                    catch (failure: PackFailure) {
                        if (failure.code != arguments.getString("expected")) throw PackFailure("EXPECTED_${arguments.getString("expected")}_GOT_${failure.code}")
                        put("rejected", failure.code)
                    }
                    check(!packs.active.exists() && packs.selection == "kotlin")
                    check(!File("/proc/self/maps").readText().contains("libtatmain_milli_delivery"))
                    put("native_loaded", false)
                }
                "install" -> {
                    put("download", packs.install(arguments.getString("url")!!))
                    phase = "private_native_load"; packs.load(requireReady = false)
                    phase = "index_import"
                    val report = Json.parseToJsonElement(ImportBridge().build(File(packs.active, "documents.jsonl").absolutePath,
                        File(packs.active, "index").absolutePath, packs.metadata.string("data_sha256"))).jsonObject
                    put("import", report)
                    File(packs.active, "ready").writeText(packs.metadata.string("data_sha256"))
                    check(packs.selection == "kotlin"); put("cases", search(packs, "kotlin"))
                }
                "native" -> {
                    phase = "select_native"; packs.selectNative()
                    phase = "native_search"; put("cases", search(packs, packs.selection))
                }
                "offline" -> {
                    check((context.getSystemService(ConnectivityManager::class.java)).activeNetwork == null)
                    check(!File(context.filesDir, "preview-authorization").exists())
                    check(packs.selection == "ranked")
                    phase = "offline_search"; put("cases", search(packs, packs.selection))
                    put("active_network", false)
                }
                "kotlin" -> { packs.selectKotlin(); put("cases", search(packs, packs.selection)) }
                "remove" -> {
                    check(!File("/proc/self/maps").readText().contains("libtatmain_milli_delivery"))
                    packs.selectKotlin(); check(packs.active.deleteRecursively()); check(!packs.active.exists())
                    put("removed", true)
                }
                "stale" -> {
                    check(!packs.active.exists()); check(packs.prefs.edit().putString("backend", "ranked").commit())
                    try { search(packs, packs.selection); error("Stale native choice silently succeeded") }
                    catch (failure: PackFailure) { check(failure.code == "MISSING"); put("rejected", failure.code) }
                    check(packs.selection == "ranked"); put("silent_fallback", false)
                }
                else -> error("Unknown probe action")
            }
            put("selected", packs.selection)
            put("ready", File(packs.active, "ready").isFile)
            put("native_mapped", File("/proc/self/maps").readLines().count { it.contains("libtatmain_milli_delivery.so") })
            put("private_storage", packs.active.absolutePath.startsWith(context.filesDir.absolutePath + "/"))
        }
        return buildJsonObject {
            put("ok", true); put("action", action); put("pid", Process.myPid()); put("uid", Process.myUid()); put("details", details)
            put("device_abis", Build.SUPPORTED_ABIS.joinToString(",")); put("process_64bit", Process.is64Bit())
            put("page_bytes", Os.sysconf(OsConstants._SC_PAGESIZE))
            put("debuggable", context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
            put("credential_present", File(context.filesDir, "preview-authorization").exists())
        }
    }

    private suspend fun search(packs: Packs, backend: String): JsonArray {
        phase = "source_import"
        val root = File(targetContext.filesDir, "corpus")
        if (!root.exists()) {
            check(root.mkdirs())
            for (name in targetContext.assets.list("corpus")!!) targetContext.assets.open("corpus/$name").use { input ->
                File(root, name).outputStream().use { output -> input.copyTo(output) }
            }
        }
        val corpus = Corpus(root)
        val expected = Json.parseToJsonElement(targetContext.assets.open("expected.json").bufferedReader().use { it.readText() }).jsonObject.getValue(backend).jsonObject
        val kotlin = TranslationSearch(load = { corpus.translations.getValue(it) })
        val native = if (backend == "ranked") {
            packs.load()
            Native(buildJsonObject {
                put("metadata", File(targetContext.filesDir, "metadata.json").also { file ->
                    targetContext.assets.open("metadata.json").use { input -> file.outputStream().use { input.copyTo(it) } }
                }.absolutePath)
                put("library", packs.library.absolutePath); put("index", File(packs.active, "index").absolutePath); put("backend", backend)
            }, corpus)
        } else { check(backend == "kotlin"); null }
        phase = "verify_$backend"
        try {
            return buildJsonArray {
                for (case in corpus.cases()) {
                    val result = if (backend == "kotlin") kotlin.search(corpus.sources.keys.toList(), case.key, 50)
                        else { native!!.validate(case); native.search(case).result }
                    val fingerprint = resultFingerprint(result)
                    check(fingerprint == expected.string(case.id)) { "Result fingerprint differs for case ${case.id}" }
                    add(buildJsonObject { put("id", case.id); put("total", result.total); put("fingerprint", fingerprint) })
                }
            }
        } finally { native?.close() }
    }
}
