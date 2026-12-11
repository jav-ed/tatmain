package com.example.quran.core.audio.queue

import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.Retry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

/** Stop/replacement invalidates the request before cancellation, so a late metadata response cannot start sound. */
internal class PlaybackPreparation(private val library: AudioLibrary, private val scope: CoroutineScope) {
    var current: PlaybackRequest? = null
        private set
    private var job: Job? = null
    private var generation = 0L

    fun cancel() {
        generation++
        current = null
        job?.cancel()
        job = null
    }

    fun run(primary: PlaybackRequest, requests: List<PlaybackRequest>, waiting: () -> Unit, retrying: (Retry) -> Unit, failed: (String) -> Unit, ready: () -> Unit) {
        cancel()
        val pending = requests.filter { library.needsPreparation(it.reciter, it.surah, it.ayahCount) }
        if (pending.isEmpty()) { ready(); return }
        val token = generation
        current = primary
        waiting()
        // Told off the player's thread: posted to it, and dropped when the request was cancelled, replaced or is ready by then.
        val onRetry: (Retry) -> Unit = { retry -> scope.launch { if (token == generation && current != null) retrying(retry) } }
        val work = scope.launch(start = CoroutineStart.LAZY) {
            try {
                for (request in pending) library.prepare(request.reciter, request.surah, request.ayahCount, onRetry)
                if (token != generation) return@launch
                current = null
                job = null
                ready()
            } catch (error: WifiRequired) {
                if (token == generation) finish("Connect to Wi-Fi and tap Play again. ${error.message}", failed)
            } catch (error: TimeoutCancellationException) {
                if (token == generation) finish("Preparing the recitation took too long. Tap Play to try again.", failed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: DownloadFailure) {
                if (token == generation) finish(when (error) {
                    is DownloadFailure.NoConnection -> "Connect to the internet, then try again."
                    is DownloadFailure.ServerSaid -> "The server could not answer right now. Try again in a moment."
                    is DownloadFailure.TimedOut -> "The recording provider did not answer in time. Try again."
                    is DownloadFailure.ChangedAtSource -> "The recitation timings could not be verified. Try again."
                    else -> "Could not prepare the recitation. Try again."
                }, failed)
            }
        }
        job = work
        work.start()
    }

    private fun finish(reason: String, failed: (String) -> Unit) {
        current = null
        job = null
        failed(reason)
    }
}
