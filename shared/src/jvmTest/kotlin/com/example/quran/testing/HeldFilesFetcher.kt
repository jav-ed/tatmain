package com.example.quran.testing

import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import okio.Path.Companion.toOkioPath
import java.io.File

/** Serves real held files for the addresses it is given, without a network: the installer under test fetches, checks and places the true bytes. An address it does not know is a 404. */
class HeldFilesFetcher(private val held: Map<String, File>) : FileFetcher {
    override suspend fun fetch(request: FetchRequest): FetchResult {
        val source = held[request.url] ?: throw DownloadFailure.ServerSaid(404)
        val bytes = source.readBytes()
        request.onStart(null)
        request.target.toFile().writeBytes(bytes)
        request.onBytes(bytes.size.toLong())
        return FetchResult(bytes.size.toLong(), resumed = false)
    }
}
