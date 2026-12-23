package com.example.quran.core.audio.loudness

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.tan

/**
 * How loud a sound is to a listener, in LUFS (ITU-R BS.1770-4, the standard of radio and streaming): treble counts more, rumble not at all, and pauses do not make a voice quieter. It is fed while the sound
 * plays, piece by piece, and knows nothing of who is heard. One channel counts as it plays on two speakers.
 *
 * The same calculation in Python, for recordings on the computer: Quran_Resources, Code/Sound/loudness.py. A change is made in both; `LoudnessTest` holds this one against its numbers.
 */
class LoudnessMeter(rate: Int, private val channels: Int) {
    init {
        require(rate > 0) { "Loudness cannot be measured at $rate samples a second" }
        require(channels in 1..2) { "Loudness is measured for one or two channels, not for $channels" }
    }

    private val filters = List(channels) { listOf(head(rate), rumble(rate)) }
    private val stepFrames = rate / 10
    private var frames = 0
    private var energy = 0.0
    private val steps = mutableListOf<Double>()

    /** The seconds measured so far. */
    val seconds: Int get() = steps.size / 10

    /** Takes in the next [count] frames of [samples] (the channels in turn, 1.0 is full scale). */
    fun add(samples: FloatArray, count: Int) {
        for (frame in 0 until count) {
            for (channel in 0 until channels) {
                val heard = filters[channel].fold(samples[frame * channels + channel].toDouble()) { value, filter -> filter.next(value) }
                energy += heard * heard * (if (channels == 1) 2 else 1)
            }
            if (++frames == stepFrames) {
                steps += energy / stepFrames
                energy = 0.0
                frames = 0
            }
        }
    }

    /** The loudness of everything so far, or null while there was no sound of at least 0.4 seconds. */
    fun loudness(): Double? {
        // Blocks of 0.4 s, a new one every 0.1 s. Silence does not count, and neither does what is 10 below the rest: the pauses between two ayat.
        val heard = steps.windowed(4) { it.average() }.filter { it > 0 && level(it) > SILENCE }
        if (heard.isEmpty()) return null
        val gate = level(heard.average()) - 10
        return level(heard.filter { level(it) > gate }.average())
    }

    private fun level(power: Double) = -0.691 + 10 * log10(power)

    private companion object {
        const val SILENCE = -70.0

        // The two filters of the standard, for any sample rate.
        fun head(rate: Int): Biquad {
            val k = tan(PI * 1681.974450955533 / rate)
            val q = 0.7071752369554196
            val high = 10.0.pow(3.999843853973347 / 20)
            val band = high.pow(0.4996667741545416)
            val a0 = 1 + k / q + k * k
            return Biquad((high + band * k / q + k * k) / a0, 2 * (k * k - high) / a0, (high - band * k / q + k * k) / a0, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0)
        }

        fun rumble(rate: Int): Biquad {
            val k = tan(PI * 38.13547087602444 / rate)
            val q = 0.5003270373238773
            val a0 = 1 + k / q + k * k
            return Biquad(1.0, -2.0, 1.0, 2 * (k * k - 1) / a0, (1 - k / q + k * k) / a0)
        }
    }

    private class Biquad(private val b0: Double, private val b1: Double, private val b2: Double, private val a1: Double, private val a2: Double) {
        private var first = 0.0
        private var second = 0.0

        fun next(x: Double): Double {
            val y = b0 * x + first
            first = b1 * x - a1 * y + second
            second = b2 * x - a2 * y
            return y
        }
    }
}
