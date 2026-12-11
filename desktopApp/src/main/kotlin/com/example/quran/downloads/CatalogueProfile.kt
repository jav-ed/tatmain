package com.example.quran.downloads

import com.example.quran.core.data.QuranRepository
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import okio.FileMetadata
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import okio.Path.Companion.toPath
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong

/** Empty-install CPU/filesystem measurement using production readers and registration; no UI, transfer or text corpus. */
fun main(args: Array<String>) = runBlocking {
    require(args.size == 3) { "Pass verified metadata.xml, new output.jsonl and sample count" }
    val metadata = TanzilMetadataParser.parse(Files.readAllBytes(java.nio.file.Path.of(args[0])).decodeToString(throwOnInvalidSequence = true))
    val output = java.nio.file.Path.of(args[1]).toAbsolutePath()
    val samples = args[2].toInt()
    require(samples in 1..9) { "Catalogue profiling needs 1–9 samples, received $samples" }
    Files.newBufferedWriter(output, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE).use { report ->
        repeat(samples) { sample ->
            val began = System.nanoTime()
            val packs = QuranRepository().recitationPacks(metadata)
            val readMs = (System.nanoTime() - began) / 1_000_000.0
            val root = Files.createTempDirectory(output.parent, "empty-downloads-")
            try {
                val files = CountedFiles(FileSystem.SYSTEM)
                val store = DownloadStore(root.toString().toPath(), files)
                // Disable background observers/workers so this measures synchronous registration only.
                val stopped = CoroutineScope(Job().apply { cancel() } + Dispatchers.Unconfined)
                val center = DownloadCenter(emptyList(), PackInstaller(NoTransfers, store), store, stopped, catalogueComplete = false)
                files.reset()
                val registration = System.nanoTime()
                center.finishCatalogue(packs)
                val registerMs = (System.nanoTime() - registration) / 1_000_000.0
                check(center.catalogueReady.value && center.states.value.size == packs.size && center.states.value.values.all { it == PackState.NotYet }) {
                    "Empty-install catalogue did not finish with exactly one NotYet state per pack"
                }
                val line = """{"sample":$sample,"catalogue_ms":$readMs,"register_ms":$registerMs,"packs":${packs.size},"files":${packs.sumOf { it.files.size }},"metadata_calls":${files.metadata.get()},"list_calls":${files.lists.get()},"identity":"${identity(packs)}"}"""
                report.appendLine(line)
                report.flush()
                println(line)
            } finally {
                // The benchmark never creates a request or audio file; an unexpected write must be investigated.
                Files.delete(root)
            }
        }
    }
}

private class CountedFiles(delegate: FileSystem) : ForwardingFileSystem(delegate) {
    val metadata = AtomicLong()
    val lists = AtomicLong()

    fun reset() { metadata.set(0); lists.set(0) }

    override fun metadataOrNull(path: Path): FileMetadata? {
        metadata.incrementAndGet()
        return super.metadataOrNull(path)
    }

    override fun list(dir: Path): List<Path> {
        lists.incrementAndGet()
        return super.list(dir)
    }
}

private object NoTransfers : FileFetcher {
    override suspend fun fetch(request: FetchRequest): FetchResult = error("Catalogue profiling must not transfer: ${request.url}")
}

private fun identity(packs: List<DownloadPack>): String {
    val hash = MessageDigest.getInstance("SHA-256")
    for (pack in packs) {
        hash.update("${pack.id}\n".toByteArray(Charsets.UTF_8))
        for (file in pack.files) hash.update("${file.url}|${file.path}|${file.sha256}|${file.bytes}\n".toByteArray(Charsets.UTF_8))
    }
    return hash.digest().joinToString("") { "%02x".format(it) }
}
