package com.example.quran.core.download

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import java.nio.file.Files

/** A folder of its own for one test, removed by the test when it is done. */
fun newTestRoot(): Path = Files.createTempDirectory("quran-downloads-test").toOkioPath()

fun sha256(bytes: ByteArray): String = bytes.toByteString().sha256().hex()

/** A pack of the given files, each named by its bytes: `url` is `https://files.test/<name>`, its place `Downloads/test/<name>`. */
fun testPack(vararg named: Pair<String, ByteArray>, id: String = "test:pack"): DownloadPack = DownloadPack(
    id = id,
    kind = AssetKind.Translation,
    titleWords = { "A test pack" },
    detailWords = { "Test" },
    provider = DataProvider.Tanzil,
    license = License.TanzilTranslation,
    files = named.map { (name, bytes) -> PackFile("https://files.test/$name", "Downloads/test/$name", sha256(bytes), bytes.size.toLong()) },
)

/**
 * A server in memory: it answers every address it knows with the bytes it was given, supports ranges like the Islamic Network CDN does,
 * and can be told to cut the connection after some bytes, to send other bytes, or to ignore ranges like Tanzil does.
 */
class FakeFetcher(
    private val files: FileSystem,
    private val served: MutableMap<String, ByteArray>,
    private val supportsRanges: Boolean = true,
) : FileFetcher {
    /** Every request that came, in order. */
    val requests = mutableListOf<FetchRequest>()

    /** After this many bytes of the next file the connection drops once. */
    var cutAfter: Int? = null

    /** Called with the address before the answer, to make the test stop, to pause or to cancel. */
    var beforeAnswer: suspend (String) -> Unit = {}

    override suspend fun fetch(request: FetchRequest): FetchResult {
        requests += request
        beforeAnswer(request.url)
        val all = served[request.url] ?: throw DownloadFailure.ServerSaid(404)
        val resumed = supportsRanges && request.resumeFrom > 0
        val from = if (resumed) request.resumeFrom.toInt() else 0
        request.onStart("\"validator-of-${request.url}\"")
        val cut = cutAfter
        val end = if (cut != null) minOf(all.size, from + cut) else all.size
        val chunk = all.copyOfRange(from, end)
        if (resumed) files.appendingSink(request.target).use { it.write(okio.Buffer().write(chunk), chunk.size.toLong()) }
        else files.write(request.target) { write(chunk) }
        request.onBytes(end.toLong())
        if (cut != null && end < all.size) {
            cutAfter = null
            throw DownloadFailure.NoConnection()
        }
        return FetchResult(end.toLong(), resumed)
    }
}
