package com.example.quran.core.audio.queue

import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.spoken.SpokenLibrary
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
internal class PlaybackPreparation(private val library: AudioLibrary, private val spoken: SpokenLibrary?, private val scope: CoroutineScope) {
    var current: PlaybackRequest? = null
        private set
    private var job: Job? = null
    private var early: Job? = null
    private var change: Job? = null
    private var generation = 0L

    fun cancel() {
        generation++
        current = null
        job?.cancel()
        job = null
        early?.cancel()
        early = null
        change?.cancel()
        change = null
    }

    fun run(primary: PlaybackRequest, requests: List<PlaybackRequest>, waiting: () -> Unit, retrying: (Retry) -> Unit, failed: (String) -> Unit, ready: () -> Unit) {
        cancel()
        val pending = requests.filter(::needed)
        if (pending.isEmpty()) { ready(); return }
        val token = generation
        current = primary
        waiting()
        // Told off the player's thread: posted to it, and dropped when the request was cancelled, replaced or is ready by then.
        val onRetry: (Retry) -> Unit = { retry -> scope.launch { if (token == generation && current != null) retrying(retry) } }
        val work = scope.launch(start = CoroutineStart.LAZY) {
            try {
                for (request in pending) prepare(request, onRetry)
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

    /**
     * Fetches what [next] needs while the recitation before it still plays. Fetched only after it had ended, the next surah would wait with the player's service and wake
     * lock gone, and with the screen off it might never start. A failure is no news yet: when its turn comes, [run] asks again and reports it.
     */
    fun ahead(next: PlaybackRequest) {
        early?.cancel()
        early = null
        if (!needed(next)) return
        early = scope.launch { quietly(listOf(next)) }
    }

    /** Fetches what a change of what is heard needs while the old one plays on, then calls [ready], also after a failure: the change itself asks again and reports it. Dropped by whatever starts in between. */
    fun meanwhile(requests: List<PlaybackRequest>, ready: () -> Unit) {
        change?.cancel()
        change = null
        val pending = requests.filter(::needed)
        if (pending.isEmpty()) { ready(); return }
        val token = generation
        change = scope.launch {
            quietly(pending)
            if (token == generation) ready()
        }
    }

    private suspend fun quietly(requests: List<PlaybackRequest>) {
        try {
            for (request in requests) prepare(request) {}
        } catch (_: WifiRequired) {
        } catch (_: TimeoutCancellationException) {
        } catch (_: DownloadFailure) {
        }
    }

    // The recitation is asked for only where it is heard: a translation alone needs no ayah times of a reciter.
    private fun needed(request: PlaybackRequest): Boolean = recitationNeeded(request) || voiceNeeded(request) != null

    private fun recitationNeeded(request: PlaybackRequest) = request.heard.recitation && library.needsPreparation(request.reciter, request.surah, request.ayahCount)

    private fun voiceNeeded(request: PlaybackRequest) = request.heard.translation?.takeIf { spoken?.isReady(it) == false }

    private suspend fun prepare(request: PlaybackRequest, onRetry: (Retry) -> Unit) {
        voiceNeeded(request)?.let { checkNotNull(spoken).prepare(it) }
        if (recitationNeeded(request)) library.prepare(request.reciter, request.surah, request.ayahCount, onRetry)
    }

    private fun finish(reason: String, failed: (String) -> Unit) {
        current = null
        job = null
        failed(reason)
    }
}
