package com.example.quran.core.design.scene.light

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The sun and the moon keep clear of the date however far down it ends. That shows only with a large text size, so it is guarded here and not found by looking. */
class BodyPathTest {
    private val path = BodyPath(base = 0.66f, apex = 0.385f, frontBase = 0.544f)
    private val radius = 0.03f

    @Test
    fun aDateAboveThePathLeavesThePathAsItWas() {
        assertEquals(0.385f, path.topFor(radius, lower = 0f, foot = path.base, wordsBottom = 0.30f), 1e-6f)
        assertEquals(0.40f, path.topFor(radius, lower = 0.015f, foot = path.base, wordsBottom = 0f), 1e-6f)
    }

    @Test
    fun aDateThatEndsLowerPushesTheTopOfThePathDownBelowIt() {
        val top = path.topFor(radius, lower = 0f, foot = path.base, wordsBottom = 0.45f)
        assertTrue(top - radius >= 0.45f, "the body at the top of its path starts at ${top - radius} of the height, the date ends at 0.45")
    }

    @Test
    fun aDateThatEndsVeryLowNeverTurnsThePathOver() {
        val top = path.topFor(radius, lower = 0f, foot = path.frontBase, wordsBottom = 0.9f)
        assertTrue(top < path.frontBase, "the top of the path ($top) stays above its foot (${path.frontBase})")
    }
}
