package com.example.quran.core.design.backdrop.grove

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** The wind is plain math, so it is tested without any drawing: it stays gentle, it never stands still for long, and it travels from left to right. */
class GroveWindTest {
    private val moments = (0 until 2400).map { it * .25f } // ten minutes in quarter seconds

    @Test
    fun theBreezeStaysGentleAndNeverStops() {
        for (place in listOf(0f, .5f, 1f)) {
            val pushes = moments.map { GroveWind.push(it, place) }
            assertTrue(pushes.all { abs(it) <= GroveWind.LIMIT }, "the wind pushes past its limit at $place")
            for (minute in pushes.chunked(240)) assertTrue(minute.max() - minute.min() > .3f, "the wind stands still for a minute at $place")
            assertTrue(moments.all { GroveWind.gust(it, place) in .22f..1f }, "a gust leaves its range at $place")
        }
    }

    @Test
    fun aGustReachesTheRightEdgeAfterTheLeft() {
        val travel = .55f / .17f
        for (t in moments) assertTrue(abs(GroveWind.gust(t + travel, 1f) - GroveWind.gust(t, 0f)) < .02f, "the gust of $t did not arrive on the right")
    }
}
