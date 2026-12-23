package com.example.quran.core.audio.sleep

import com.example.quran.core.audio.engine.AudioEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Runs the sleep timer of a [PlaybackController] on [scope], which must run where the engine may be called: the main thread for ExoPlayer and AVPlayer. */
internal class SleepClock(private val engine: AudioEngine, private val scope: CoroutineScope) {
    private val _timer = MutableStateFlow<SleepTimer>(SleepTimer.Off)
    val timer: StateFlow<SleepTimer> = _timer.asStateFlow()
    private var job: Job? = null

    fun after(minutes: Int) {
        require(minutes > 0) { "A sleep timer of $minutes minutes makes no sense" }
        cancel()
        _timer.value = SleepTimer.Counting(minutes * SECONDS_PER_MINUTE, minutes)
        job = scope.launch {
            var left = minutes * SECONDS_PER_MINUTE
            while (left > 0) {
                delay(MILLIS_PER_SECOND)
                left--
                _timer.value = SleepTimer.Counting(left, minutes)
                if (left < SLEEP_FADE_SECONDS) engine.setVolume(left.toFloat() / SLEEP_FADE_SECONDS)
            }
            // Paused, not stopped: the recitation can be taken up again, at full volume.
            engine.pause()
            engine.setVolume(FULL_VOLUME)
            _timer.value = SleepTimer.Off
        }
    }

    fun atEndOfSurah() {
        cancel()
        _timer.value = SleepTimer.AtEndOfSurah
    }

    fun cancel() {
        job?.cancel()
        job = null
        if (_timer.value is SleepTimer.Counting) engine.setVolume(FULL_VOLUME)
        _timer.value = SleepTimer.Off
    }

    private companion object {
        const val SECONDS_PER_MINUTE = 60
        const val MILLIS_PER_SECOND = 1_000L
        const val FULL_VOLUME = 1f
    }
}
