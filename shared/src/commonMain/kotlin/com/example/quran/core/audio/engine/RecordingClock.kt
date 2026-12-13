package com.example.quran.core.audio.engine

import com.example.quran.core.audio.PlayerState
import kotlinx.coroutines.flow.StateFlow

/** Source milliseconds for the time controls of a surah without ayah marks. */
data class RecordingTime(val position: Int, val duration: Int)

/** The clock belongs to one player. It is read on demand on the platform player thread. */
class RecordingClock internal constructor(private val engine: AudioEngine, private val state: StateFlow<PlayerState>) {
    /** An open sheet can outlive its recording while it slides away. Never show or seek the next file with its controls. */
    fun read(forState: PlayerState.Playing): RecordingTime? {
        val current = state.value as? PlayerState.Playing ?: return null
        if (current.following || current.reciter != forState.reciter || current.ayah.surah != forState.ayah.surah) return null
        val length = engine.durationMillis() ?: return null
        check(length in 1..Int.MAX_VALUE.toLong()) { "Invalid duration ${length}ms for ${current.reciter.id}, surah ${current.ayah.surah}" }
        val position = engine.positionMillis()
        check(position >= 0) { "Negative playback position ${position}ms for ${current.reciter.id}, surah ${current.ayah.surah}" }
        return RecordingTime(position.coerceAtMost(length).toInt(), length.toInt())
    }

    fun seek(forState: PlayerState.Playing, millis: Int) {
        val time = checkNotNull(read(forState)) { "No active whole recording with a known duration for ${forState.reciter.id}, surah ${forState.ayah.surah}" }
        require(millis in 0..time.duration) { "Seek to ${millis}ms outside recording of ${time.duration}ms for ${forState.reciter.id}, surah ${forState.ayah.surah}" }
        engine.seekTo(millis.toLong())
    }
}
