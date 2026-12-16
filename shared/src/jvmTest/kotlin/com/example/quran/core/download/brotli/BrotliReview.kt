package com.example.quran.core.download.brotli

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.DownloadSettingsStore
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.transfer.KtorFileFetcher
import com.example.quran.core.prayer.adhan.AdhanVoices
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okio.FileSystem

/** Manual HTTPS integration check. Read every staged file through the app transport and decoder. */
fun main(args: Array<String>) = runBlocking {
    val port = args[0].toInt()
    require(port in 1024..65535)
    val stage = File(args[1])
    val root = newTestRoot()
    val job = SupervisorJob()
    try {
        val preferences = PreferenceDataStoreFactory.create(scope = CoroutineScope(coroutineContext + job)) {
            File(root.toString(), "policy.preferences_pb")
        }
        val policy = DownloadPolicy(DownloadSettingsStore(preferences), null, CoroutineScope(coroutineContext + job))
        policy.load()
        KtorFileFetcher().use { client ->
            val delivery = BrotliDelivery(
                PolicyFileFetcher(client, policy), root / "installed", "https://127.0.0.1:$port/adhan/timings/",
                "adhan/timings", File(stage, "review-public.der").readBytes(), 65536,
            )
            val batch = delivery.open()
            val originals = File(stage, "public").listFiles()!!.filter { it.extension == "json" && it.name != "brotli.json" }
            val byVoice = originals.filter { it.name != "index.json" }.associateBy { it.name.substringBeforeLast("-v") }
            check(byVoice.size == originals.size - 1 && byVoice.keys == AdhanVoices.load().map { it.id }.toSet()) {
                "Staged timing IDs differ from the app catalogue"
            }
            // Ask for one voice first, then all. The second pass must reuse the first verified files.
            for (file in listOf(File(stage, "public/index.json"), byVoice.getValue(AdhanVoices.DEFAULT_ID)) + originals) {
                val expected = file.readBytes()
                val target = batch.install(file.name) { check(it.toByteArray().contentEquals(expected)) { "Wrong decoded ${file.name}" } }
                check(target.toFile().readBytes().contentEquals(expected)) { "Wrong installed ${file.name}" }
            }
            println("Brotli HTTPS verified ${originals.size} files through the app decoder")
        }
    } finally {
        job.cancelAndJoin()
        FileSystem.SYSTEM.deleteRecursively(root)
    }
}
