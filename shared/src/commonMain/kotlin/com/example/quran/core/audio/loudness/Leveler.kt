package com.example.quran.core.audio.loudness

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow

/**
 * Makes a sound louder or quieter by [gainDb] while it plays, and never lets it go over the ceiling: a peak that would is turned down smoothly before it comes, so nothing is cut off or distorted. It works
 * in slices of a millisecond and sees [AHEAD] of them coming, so the sound leaves it about 7 ms later than it came. Every frame that goes in comes out, the last ones with [finish].
 *
 * The recording itself is never changed, only what is heard. Same calculation as `leveled` in Quran_Resources, Code/Sound/loudness.py, held against its numbers by `LoudnessTest`.
 */
class Leveler(rate: Int, private val channels: Int, gainDb: Double) {
    private val gain = 10.0.pow(gainDb / 20)
    private val sliceFrames = rate / 1000
    private val back = 1 - exp(-0.001 / RELEASE_SECONDS)

    init {
        require(sliceFrames > 0) { "A sound of $rate samples a second is too coarse to be leveled" }
        require(channels > 0) { "A sound of $channels channels cannot be leveled" }
    }

    // The slices that wait for what comes after them, each with what its loudest sample allows.
    private class Slice(val samples: FloatArray, val allowed: Double, val frames: Int)
    private val waiting = ArrayDeque<Slice>()
    private var filling = FloatArray(sliceFrames * channels)
    private var filled = 0

    private var held = 1.0
    private val lately = ArrayDeque<Double>() // the last [AHEAD] + 1 values of [held]; their average is the turn at an edge
    private var edge: Double? = null // the turn at the start of the first waiting slice

    /** Takes in [count] frames of [samples] (the channels in turn, 1.0 is full scale) and gives [out] what is ready, in pieces that are valid only during the call. */
    fun add(samples: FloatArray, count: Int, out: (FloatArray, Int) -> Unit) {
        for (index in 0 until count * channels) {
            filling[filled++] = (samples[index] * gain).toFloat()
            if (filled == filling.size) takeSlice(out)
        }
    }

    /** Gives the rest. Afterwards the leveler is used up. */
    fun finish(out: (FloatArray, Int) -> Unit) {
        if (filled > 0) takeSlice(out)
        val last = waiting.lastOrNull() ?: return
        // Nothing comes after the end, so the last slice stands for what would.
        while (waiting.first().frames > 0) {
            waiting += Slice(FloatArray(0), last.allowed, 0)
            giveReady(out)
        }
    }

    private fun takeSlice(out: (FloatArray, Int) -> Unit) {
        var peak = 0f
        for (index in 0 until filled) peak = maxOf(peak, abs(filling[index]))
        waiting += Slice(filling, min(1.0, CEILING / maxOf(peak.toDouble(), 1e-9)), filled / channels)
        filling = FloatArray(sliceFrames * channels)
        filled = 0
        giveReady(out)
    }

    private fun giveReady(out: (FloatArray, Int) -> Unit) {
        // The turn at the end of a slice needs the [AHEAD] edges after it, so a slice waits until that many have come.
        if (edge == null) {
            if (waiting.size < AHEAD + 1) return
            edge = turnAt(0)
        }
        while (waiting.size >= AHEAD + 2 && waiting.first().frames > 0) {
            val from = checkNotNull(edge)
            val to = turnAt(1)
            val slice = waiting.removeFirst()
            for (frame in 0 until slice.frames) {
                val turn = (from + (to - from) * frame / sliceFrames).toFloat()
                for (channel in 0 until channels) slice.samples[frame * channels + channel] *= turn
            }
            edge = to
            out(slice.samples, slice.frames)
        }
    }

    // An edge between two slices obeys both. The lowest of the coming ones is taken at once and let go slowly; the average over the same stretch makes the way there smooth and still low enough at every edge.
    private fun turnAt(first: Int): Double {
        var low = 1.0
        for (index in first..first + AHEAD) low = min(low, min(if (index == 0) 1.0 else waiting[index - 1].allowed, waiting[index].allowed))
        held = min(low, held + (1 - held) * back)
        if (lately.isEmpty()) repeat(AHEAD) { lately += held }
        lately += held
        if (lately.size > AHEAD + 1) lately.removeFirst()
        return lately.average()
    }

    companion object {
        const val AHEAD = 6
        const val RELEASE_SECONDS = 0.12

        /** -1 dB below full scale; the margin holds what a speaker adds between two samples. */
        val CEILING = 10.0.pow(-1.0 / 20)
    }
}
