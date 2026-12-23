package com.example.quran.core.audio.loudness

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The Kotlin calculation against the Python one (Code/Development/Speech/Loudness/reference.py prints these numbers), on an artificial sound that comes in uneven pieces like in the player. */
class LoudnessTest {
    private class Expected(val rate: Int, val channels: Int, val loudness: Double, val leveled: Double, val samples: List<Double>)

    private val expected = listOf(
        Expected(48000, 2, -12.544, -9.685, listOf(0.87118, 0.80321, -0.00364, 0.06417, 0.8149, 0.25684)),
        Expected(22050, 1, -12.814, -9.885, listOf(-0.50434, -0.21853, 0.41394, -0.14289, 0.15236, 0.28011)),
    )

    @Test
    fun theSameNumbersAsThePythonCalculationAndNoFrameLost() = expected.forEach { case ->
        val sound = made(case.rate, case.channels)
        assertEquals(case.loudness, loudnessOf(sound, case), 0.01)

        val out = mutableListOf<Float>()
        val take = { piece: FloatArray, frames: Int -> for (index in 0 until frames * case.channels) out += piece[index] }
        val leveler = Leveler(case.rate, case.channels, gainDb = 6.0)
        pieces(sound, case.channels) { piece, frames -> leveler.add(piece, frames, take) }
        leveler.finish(take)

        assertEquals(sound.size, out.size)
        val louder = out.toFloatArray()
        assertTrue(louder.maxOf { abs(it) } <= Leveler.CEILING + 1e-4, "A peak went over the ceiling")
        assertEquals(case.leveled, loudnessOf(louder, case), 0.01)
        listOf(0, 3, 201, 399, 1000, 2700).forEachIndexed { index, slice ->
            assertEquals(case.samples[index], louder[(case.rate / 1000 * slice + 7) * case.channels].toDouble(), 0.0005, "${case.rate}, slice $slice")
        }
    }

    @Test
    fun aVoiceIsLearnedOnceAndLeveledFromTheNextQueueOn() {
        var kept = emptyMap<String, Double>()
        val voices = VoiceLoudness { kept = it }
        assertEquals(VoiceLoudness.TARGET - MEASURED_VOICES.getValue("mp3quran.259"), voices.gainOf("mp3quran.259"), 0.001)
        voices.learn("quiet", -30.0)
        assertEquals(0.0, voices.gainOf("quiet")) // It is playing now: no jump in the middle.
        voices.renew()
        assertEquals(VoiceLoudness.MOST, voices.gainOf("quiet"))
        assertEquals(mapOf("quiet" to -30.0), kept)
    }

    private fun loudnessOf(sound: FloatArray, case: Expected): Double {
        val meter = LoudnessMeter(case.rate, case.channels)
        pieces(sound, case.channels, meter::add)
        return checkNotNull(meter.loudness())
    }

    private fun pieces(sound: FloatArray, channels: Int, take: (FloatArray, Int) -> Unit) {
        var frame = 0
        while (frame < sound.size / channels) {
            val frames = minOf(1 + frame % 1151, sound.size / channels - frame)
            take(sound.copyOfRange(frame * channels, (frame + frames) * channels), frames)
            frame += frames
        }
    }

    private fun made(rate: Int, channels: Int): FloatArray {
        var seed = 1L
        return FloatArray(rate * 3 * channels) { index ->
            val frame = index / channels
            val size = if (frame % (rate * 3 / 4) >= rate / 2) 0.0 else if (frame % (rate / 5) < rate / 200) 0.9 else 0.2
            seed = (seed * 1103515245 + 12345) % 2147483648
            ((seed / 1073741824.0 - 1) * size).toFloat()
        }
    }
}
