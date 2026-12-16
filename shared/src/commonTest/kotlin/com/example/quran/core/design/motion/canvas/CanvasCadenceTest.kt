package com.example.quran.core.design.motion.canvas

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CanvasCadenceTest {
    @Test
    fun settledMotionAdvancesOneSecondAtEachDisplayRate() {
        for (rate in listOf(60, 90, 120)) {
            val cadence = CanvasCadence(settleWhenIdle = true)
            repeat(50) { assertTrue(cadence.due(100_000_000L)) }
            assertTrue(cadence.settled)
            var last = 0L
            var count = 0
            for (tick in 1..rate) {
                val now = tick * 1_000_000_000L / rate
                if (cadence.due(now - last)) {
                    count++
                    last = now
                }
            }
            assertEquals(15, count)
            assertEquals(1_000_000_000L, last)
            assertTrue(cadence.due(2_000_000_000L))
            assertFalse(cadence.settled)
        }
    }

    @Test
    fun ordinaryMotionNeverSettles() {
        val cadence = CanvasCadence(settleWhenIdle = false)
        repeat(200) { assertTrue(cadence.due(34_000_000L)) }
        assertFalse(cadence.settled)
        assertFalse(cadence.due(16_000_000L))
    }
}
