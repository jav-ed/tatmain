package com.example.quran

import android.util.Log
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.quran.core.app.AppState
import com.example.quran.core.download.model.*
import com.example.quran.core.download.transfer.*
import com.example.quran.viewmodel.AppViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.net.Socket

private const val BENCH = "https://scroll.test/"
private const val LENGTH = 16L * 1024 * 1024

// The host supplies only synthetic bytes over USB. Other requests use the app's normal transport.
class ScrollFetcher(private val normal: FileFetcher) : FileFetcher {
    override suspend fun fetch(request: FetchRequest): FetchResult {
        if (!request.url.startsWith(BENCH)) return normal.fetch(request)
        return withContext(Dispatchers.IO) {
            request.beforeSend()
            Socket("127.0.0.1", 38643).use { socket ->
                socket.soTimeout = 8000
                val buffer = ByteArray(16384)
                var read = 0L
                val input = socket.getInputStream()
                File(request.target.toString()).outputStream().buffered().use { out ->
                    request.onStart(null)
                    while (read < LENGTH) {
                        ensureActive()
                        val size = input.read(buffer)
                        check(size > 0) { "Benchmark transfer ended after $read bytes" }
                        out.write(buffer, 0, size)
                        read += size
                        request.onBytes(read)
                    }
                }
                check(read == LENGTH)
                FetchResult(read, false)
            }
        }
    }
}

fun MainActivity.prepareScrollBench() {
    check(packageName == "com.javedab.tatmain.scrollbench")
    lifecycleScope.launch {
        delay(3000)
        val model = ViewModelProvider(this@prepareScrollBench)[AppViewModel::class.java]
        val ready = model.state.filterIsInstance<AppState.Ready>().first()
        val center = checkNotNull(ready.downloads)
        center.catalogueReady.first { it }
        center.states.first { states -> states.values.none { it is PackState.Working } }
        val packs = (1..12).map { n ->
            DownloadPack("scroll:$n", AssetKind.Recitation, "Load $n", "USB fixture", DataProvider.OurDrawings, License.OurDrawings,
                listOf(PackFile("$BENCH$n", "ScrollBench/$n.bin", null, LENGTH)))
        }
        center.add(packs)
        Log.i("ScrollBench", "Ready with ${center.packs.size} packs")
        File(filesDir, "bench-ready").writeText("ready")
        for (round in 1..2) {
            val start = File(filesDir, "start-$round")
            while (!start.exists()) delay(100)
            val requested = packs.chunked(6)[round - 1].map { it.id }
            center.getAll(requested)
            center.states.first { states -> requested.all { states[it] == PackState.Ready } }
            // Reclaim the fixture between rounds, including on small emulator partitions.
            requested.forEach { center.remove(it) }
            center.states.first { states -> requested.all { states[it] == PackState.NotYet } }
            File(filesDir, "done-$round").writeText("done")
        }
    }
}
