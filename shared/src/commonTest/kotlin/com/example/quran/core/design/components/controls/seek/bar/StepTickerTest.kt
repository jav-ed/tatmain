package com.example.quran.core.design.components.controls.seek.bar

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** When the phone ticks under a finger on the ruler: at each cell it enters, at most every 28 ms, and never because the grain of the ruler changed. */
class StepTickerTest {
    private var time = 0L
    private val ticker = StepTicker(minGapMillis = 28L, now = { time })

    @Test
    fun aTickIsGivenForEachCellTheFingerEntersAndNotForTheOneItCameDownIn() {
        ticker.reset(10.2f, unit = 1)
        assertFalse(ticker.crossed(10.9f, 1))
        time = 100L
        assertTrue(ticker.crossed(11.1f, 1))
        // Back over the same edge is felt too.
        time = 200L
        assertTrue(ticker.crossed(10.9f, 1))
        time = 300L
        assertFalse(ticker.crossed(10.5f, 1))
    }

    @Test
    fun aFastHandGetsATextureAndNotABuzz() {
        ticker.reset(10f, unit = 1)
        time = 100L
        assertTrue(ticker.crossed(11f, 1))
        // Inside the gap: skipped, and not saved up for the next move.
        time = 110L
        assertFalse(ticker.crossed(12f, 1))
        time = 120L
        assertFalse(ticker.crossed(12.5f, 1))
        time = 130L
        assertTrue(ticker.crossed(13f, 1))
    }

    @Test
    fun theGrainChangingUnderTheFingerGivesNoTickOfItsOwn() {
        // On the bar the grain is a tenth; the finger goes up and the ruler is read ayah by ayah.
        ticker.reset(10f, unit = 10)
        time = 100L
        assertFalse(ticker.crossed(10.4f, 1))
        time = 200L
        assertTrue(ticker.crossed(11f, 1))
    }
}
