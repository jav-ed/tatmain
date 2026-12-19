package com.example.quran.adhan

import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanProgress
import com.example.quran.core.prayer.adhan.PreviewLoop
import com.example.quran.core.prayer.adhan.PreviewOptions
import com.example.quran.core.prayer.adhan.PreviewRate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Progress for every playback mode. Extra controls belong exclusively to an explicit preview. */
internal class AdhanSession(
    private val media: MediaPlayer,
    private val voice: String,
    private val openingMs: Int,
    private val generation: Long,
    private val preview: Boolean,
    private val fail: (String) -> Unit,
) {
    private val length = media.duration - openingMs
    private var ticker: Job? = null
    private var seeking = false
    private var restartAfterSeek = false
    private var closed = false
    private val current get() = !closed && generation == AdhanStatus.generation

    fun start(scope: CoroutineScope) {
        if (!preview) media.setOnSeekCompleteListener(null)
        else media.setOnSeekCompleteListener {
            if (current) protect("finish seek") {
                seeking = false
                if (restartAfterSeek && AdhanStatus.state.value is AdhanPlayback.Playing) resumeMedia()
                restartAfterSeek = false
                publish()
            }
        }
        ticker = scope.launch {
            while (current) {
                val loop = if (preview) AdhanStatus.options.value.loop else null
                var wait = if (preview) 100L else 200L
                protect("read playback position") {
                    val position = publish()
                    if (loop != null && !seeking && media.isPlaying) {
                        if (position >= loop.endMs) seek(loop.startMs)
                        else wait = (loop.endMs - position).toLong().coerceIn(16L, wait)
                    }
                }
                delay(wait)
            }
        }
    }

    /** At end-of-file, starting before seek completes can play the excluded introduction. */
    fun repeatAtEnd(): Boolean {
        val loop = AdhanStatus.options.value.loop?.takeIf { preview } ?: return false
        if (!current || AdhanStatus.state.value !is AdhanPlayback.Playing) return false
        protect("repeat recording") {
            restartAfterSeek = true
            seek(loop.startMs)
        }
        return true
    }

    fun control(intent: Intent) {
        if (!preview || !current) return
        protect("apply ${intent.action}") {
            when (intent.action) {
                "options" -> {
                    val rate = PreviewRate.valueOf(checkNotNull(intent.getStringExtra("rate")))
                    val loop = if (intent.hasExtra("from")) PreviewLoop(intent.getIntExtra("from", -1), intent.getIntExtra("until", -1)) else null
                    val choice = PreviewOptions(rate, loop).checkedFor(length)
                    // Setting playbackParams on a paused MediaPlayer would start it.
                    if (rate != AdhanStatus.options.value.rate && media.isPlaying) setRate(rate)
                    AdhanStatus.options.value = choice
                }
                "pause" -> if (AdhanStatus.state.value is AdhanPlayback.Playing) {
                    if (media.isPlaying) media.pause()
                    AdhanStatus.state.value = AdhanPlayback.Paused(voice)
                }
                "resume" -> if (AdhanStatus.state.value is AdhanPlayback.Paused) {
                    if (!restartAfterSeek) resumeMedia()
                    AdhanStatus.state.value = AdhanPlayback.Playing(voice)
                }
                "seek" -> seek(intent.getIntExtra("position", -1))
                else -> error("Unknown preview command ${intent.action}")
            }
        }
    }

    private fun resumeMedia() {
        val rate = AdhanStatus.options.value.rate
        // Setting the speed on a paused player starts the sound but never tells Android's audio service, which then kept the adhan listed as
        // paused and gave the headphone buttons back to the recitation (seen on the phone, 2026-12-19). start() is what reports it.
        if (media.playbackParams.speed != rate.speed) setRate(rate)
        media.start()
    }

    private fun setRate(rate: PreviewRate) {
        media.playbackParams = media.playbackParams.setSpeed(rate.speed)
    }

    private fun seek(position: Int) {
        require(position in 0..length) { "Position ${position}ms outside 0..${length}ms" }
        seeking = true
        if (Build.VERSION.SDK_INT >= 26) media.seekTo((openingMs + position).toLong(), MediaPlayer.SEEK_CLOSEST)
        else media.seekTo(openingMs + position)
    }

    private fun publish(): Int {
        val position = (media.currentPosition - openingMs).coerceIn(0, length)
        AdhanStatus.progress.value = AdhanProgress(position, length)
        return position
    }

    private inline fun protect(action: String, block: () -> Unit) {
        try {
            block()
        } catch (problem: RuntimeException) {
            fail("Adhan '$voice' could not $action: ${problem.message ?: problem::class.simpleName}")
        }
    }

    fun close() {
        closed = true
        ticker?.cancel()
        AdhanStatus.options.value = PreviewOptions()
        AdhanStatus.progress.value = null
    }
}
