package com.example.quran.core.prayer.adhan

import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** An envelope of the audible interval. Only the measurements ship, never a copy of the recording. */
internal class VoiceWaveform private constructor(
    private val bytes: Long,
    private val opening: Int,
    private val duration: Int,
    private val levels: IntArray,
) {
    // Pool instead of sampling one point. A narrow bar must still show short calls and breaths.
    fun bars(count: Int, lengthMs: Int = duration - opening): FloatArray {
        require(count > 0) { "A waveform needs at least one bar, got $count" }
        require(lengthMs in 1..duration - opening) { "Waveform interval ${lengthMs}ms exceeds ${duration - opening}ms" }
        // A short sound check should show the opening, never the entire recording compressed into eight seconds.
        val used = (levels.size.toLong() * lengthMs / (duration - opening)).toInt().coerceAtLeast(1)
        return FloatArray(minOf(count, levels.size)) { bar ->
            val start = bar * used / minOf(count, levels.size)
            val end = ((bar + 1) * used / minOf(count, levels.size)).coerceAtLeast(start + 1)
            var peak = 0
            for (i in start until end) peak = maxOf(peak, levels[i])
            peak / 100f
        }
    }

    companion object {
        private val lock = Mutex()
        private var loaded: Map<String, VoiceWaveform>? = null

        suspend fun forVoice(voice: AdhanVoice): VoiceWaveform {
            val waves = lock.withLock {
                loaded ?: withContext(Dispatchers.Default) {
                    parse(Res.readBytes("files/adhan/waveforms.txt").decodeToString(throwOnInvalidSequence = true))
                }.also { loaded = it }
            }
            val wave = checkNotNull(waves[voice.id]) { "Missing waveform for ${voice.id}. Run Adhan/waveforms.py for the current catalogue." }
            check(wave.opening == voice.startMs && wave.duration == voice.durationMs && wave.bytes == voice.pack.bytes) {
                "Waveform for ${voice.id} disagrees with the recording size, opening or duration. Regenerate it from the reviewed file."
            }
            return wave
        }

        internal fun parse(text: String): Map<String, VoiceWaveform> = buildMap {
            for (row in text.lineSequence().filter { it.isNotBlank() }) {
                val fields = row.split('|')
                val id = fields.first()
                require(fields.size == 5 && id.isNotBlank() && id !in this) { "Invalid or repeated adhan waveform '$id'" }
                val levels = fields[4].split(',').map { it.toInt() }.toIntArray()
                require(levels.size == 576 && levels.all { it in 0..100 } && levels.max() == 100) {
                    "Adhan waveform '$id' needs 576 normalized measurements with a peak of 100"
                }
                put(id, VoiceWaveform(fields[1].toLong(), fields[2].toInt(), fields[3].toInt(), levels))
            }
        }
    }
}
