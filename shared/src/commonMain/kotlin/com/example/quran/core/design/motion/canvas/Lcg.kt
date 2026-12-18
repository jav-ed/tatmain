package com.example.quran.core.design.motion.canvas

/**
 * A small random number generator with a fixed seed. The leaves of the olive tree, the drops of the rain and the stars of the turning sky come from it, so a picture is the same on every
 * device and on every start: nothing in a calm picture is left to chance.
 */
internal class Lcg(private var seed: Long) {
    /** The next number from 0 up to 1. */
    fun next(): Float {
        seed = seed * MULTIPLIER % MODULUS
        return seed / MODULUS.toFloat()
    }

    /** The next number from [from] up to [to]. */
    fun between(from: Float, to: Float): Float = from + (to - from) * next()
}

private const val MULTIPLIER = 16_807L
private const val MODULUS = 2_147_483_647L
