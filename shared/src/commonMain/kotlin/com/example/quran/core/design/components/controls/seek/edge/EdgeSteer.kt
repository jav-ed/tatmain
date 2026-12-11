package com.example.quran.core.design.components.controls.seek.edge

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * How a finger on the reader's edge becomes an ayah (owner, 2026-12-05: "if you are scrolling fast or if you're scrolling slowly, this maybe should also have some kind of impact"). Pure arithmetic over
 * pixels and milliseconds, so it is tested without a screen.
 *
 * The track is the whole height of the edge, from [top] to [bottom], and the thumb rests where the reader is in the surah, so the room below the finger stands for the ayat ahead and the room above for
 * those behind (owner, 2026-12-05: a thumb that started at the foot had no room left to go on). Two gears, chosen by the speed of the finger:
 * - **Slow:** every [finePxPerStep] of travel is one ayah, wherever the finger is, so an ayah is aimed at with ease.
 * - **Fast:** the rest of the surah in the way the finger goes is spread over the room that is left in that way: going down, the foot of the track is the last ayah; going up, its top is the first. So
 *   the ends are always at the edges of the screen, a fast move never runs out of room, and it goes on from where the finger is, so a change of gear never jumps. In a surah of [COARSE_FROM] steps or
 *   more the step goes by tens ([step]), and the ends are exact.
 *
 * Above [top] and below [bottom] lie the end zones (owner, 2026-12-05: "if we are going completely down, then we must reach the end", with "a bit of margin"): a finger in the lower one is at the
 * last ayah and one in the upper at the first, in either gear, once it goes in that way, so the ends never need the very edge of the screen.
 *
 * Going fast takes over at once; going slow only once the finger has been slow for [settleMillis], so a short hesitation in a long flick does not zoom the lens in and out.
 */
internal class EdgeSteer(
    private val min: Int,
    private val max: Int,
    private val top: Float,
    private val bottom: Float,
    private val finePxPerStep: Float,
    private val fastPxPerSecond: Float,
    private val slowPxPerSecond: Float,
    private val settleMillis: Long,
) {
    init {
        require(max > min) { "The edge steers over at least two steps, it was given $min to $max" }
        require(bottom > top) { "The track of the edge runs down from its top, it was given $top to $bottom" }
    }

    /** Where the finger is, in steps, between [min] and [max]. */
    var position = min.toFloat()
        private set

    /** True in the slow gear. */
    var fine = true
        private set

    private var lastY = 0f
    private var lastRawY = 0f
    private var lastMillis = 0L
    private var speed = 0f
    private var slowSince = NOT_SLOW

    fun start(y: Float, at: Float, millis: Long) {
        position = at.coerceIn(min.toFloat(), max.toFloat())
        fine = true
        speed = 0f
        slowSince = NOT_SLOW
        lastY = y.coerceIn(top, bottom)
        lastRawY = y
        lastMillis = millis
    }

    /** The finger moved to [y] at [millis]: returns the new [position]. */
    fun move(y: Float, millis: Long): Float {
        val at = y.coerceIn(top, bottom)
        val elapsed = (millis - lastMillis).coerceAtLeast(1L)
        // The speed is smoothed over a few moves: one jittery event must not change the gear.
        speed += (abs(y - lastRawY) / elapsed * 1000f - speed) * SMOOTHING
        shiftGear(millis)
        position = when {
            // Only a finger going into a zone takes its end: one that came down in it near the end (the thumb of ayah 280 rests there) can still be moved back out of it.
            y >= bottom && y > lastRawY -> max.toFloat()
            y <= top && y < lastRawY -> min.toFloat()
            // The move is counted from where the finger really was, so one that came down in a zone moves at once when it goes back out of it.
            else -> (position + if (fine) (y - lastRawY) / finePxPerStep else spread(y - lastRawY)).coerceIn(min.toFloat(), max.toFloat())
        }
        lastY = at
        lastRawY = y
        lastMillis = millis
        return position
    }

    /** The step the finger is at: the exact ayah in the slow gear, the nearest ten in the fast one, and the first and the last ayah exactly. */
    fun step(): Int {
        val exact = position.roundToInt()
        if (fine || max - min < COARSE_FROM || exact <= min || exact >= max) return exact
        return ((position / COARSE).roundToInt() * COARSE).coerceIn(min, max)
    }

    // The fast gear: the steps left in the way of [dy] over the pixels left in that way, so the edge of the screen is the end of the surah.
    private fun spread(dy: Float): Float {
        if (dy == 0f) return 0f
        val room = if (dy > 0f) bottom - lastY else lastY - top
        val left = if (dy > 0f) max - position else position - min
        if (room <= 0f) return 0f
        return dy * left / room
    }

    private fun shiftGear(millis: Long) {
        if (speed >= fastPxPerSecond) {
            fine = false
            slowSince = NOT_SLOW
            return
        }
        if (fine || speed > slowPxPerSecond) {
            slowSince = NOT_SLOW
            return
        }
        if (slowSince == NOT_SLOW) slowSince = millis
        if (millis - slowSince >= settleMillis) fine = true
    }

    private companion object {
        const val SMOOTHING = 0.35f
        const val COARSE = 10

        // Tens are a help only where there are many of them: a short surah keeps every ayah in the fast gear too.
        const val COARSE_FROM = 40
        const val NOT_SLOW = -1L
    }
}
