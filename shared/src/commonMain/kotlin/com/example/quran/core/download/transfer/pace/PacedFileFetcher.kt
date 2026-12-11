package com.example.quran.core.download.transfer.pace

import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.delay

/**
 * Asks a server that counts its requests no faster than [pace] allows, and waits out its "too often" instead of failing the pack. A request the server did not answer at all is asked again too,
 * because a timeout is how Islamic Network says the same. An answer that began is never asked again here: the installer continues such a file by its own rules.
 */
class PacedFileFetcher(private val delegate: FileFetcher, private val pace: RequestPace) : FileFetcher {
    override suspend fun fetch(request: FetchRequest): FetchResult {
        if (!pace.applies(request.url)) return delegate.fetch(request)
        var answered = false
        val watched = request.copy(onStart = { answered = true; request.onStart(it) })
        var tried = 0
        while (true) {
            delay(pace.reserve(request.url))
            request.beforeSend() // the reader may have chosen Wi-Fi only during the wait
            try {
                return delegate.fetch(watched)
            } catch (failure: DownloadFailure) {
                tried++
                val tooOften = failure is DownloadFailure.ServerSaid && failure.code == RequestPace.ASKED_TOO_OFTEN
                if (tooOften) pace.hold(request.url) // also after the last try, for the player and the next file
                if (tried == RequestPace.TRIES || answered || !tooOften && failure !is DownloadFailure.TimedOut) throw failure
                request.onRetry(RequestPace.retryAfter(tried))
            }
        }
    }
}
