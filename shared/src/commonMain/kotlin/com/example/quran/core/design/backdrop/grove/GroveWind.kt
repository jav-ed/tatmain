package com.example.quran.core.design.backdrop.grove

import kotlin.math.floor
import kotlin.math.sin

/**
 * One wind for the whole grove, so it moves as one breeze and not as separate toys. A [place] is where something stands across the page, 0 at the left edge and 1 at the right: a gust arrives on the
 * left and travels to the right, and a branch bends first where it is stiff and last at its tips (the caller asks for an earlier moment there).
 */
internal object GroveWind {
    /** How strong the breeze is, from .22 in the lulls to 1 in a gust that takes several seconds to come and go. */
    fun gust(seconds: Float, place: Float): Float {
        val swell = noise(seconds * .17f - place * .55f + 3f)
        return .22f + .78f * swell * swell * (3f - 2f * swell)
    }

    /** How far the breeze pushes at a moment, more to one side than to the other, within ±[LIMIT]. */
    fun push(seconds: Float, place: Float): Float =
        gust(seconds, place) * (.45f + .55f * sin(seconds * .9f - place * 2.6f) + .28f * sin(seconds * 1.7f - place * 4.1f + 1f))

    /** The small quick trembling of one leaf, in radians. */
    fun flutter(seconds: Float, place: Float, leaf: OliveLeaf): Float {
        val gust = gust(seconds, place)
        return sin(seconds * (2.1f + leaf.tint * 1.3f) + leaf.phase) * .10f * gust + sin(seconds * 4.7f + leaf.phase * 2f) * .035f * gust * gust
    }

    const val LIMIT = 1.28f

    // Smooth noise: a fixed number at every whole step and a soft way between them.
    private fun noise(x: Float): Float {
        val step = floor(x)
        val way = x - step
        val soft = way * way * (3f - 2f * way)
        return mark(step) + (mark(step + 1f) - mark(step)) * soft
    }

    private fun mark(step: Float): Float = (sin(step * 127.1f) * 437.585f).let { it - floor(it) }
}
