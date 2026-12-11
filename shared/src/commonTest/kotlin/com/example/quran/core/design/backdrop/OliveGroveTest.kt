package com.example.quran.core.design.backdrop

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The olive grove's motion is plain math, so it is tested without any drawing: bounded, alive and repeatable. */
class OliveGroveTest {
    private val moments = (0..2400).map { it * 0.25f } // ten minutes in quarter seconds

    @Test
    fun theBreezeStaysInItsRange() {
        for (t in moments) {
            assertTrue(abs(windAt(t)) <= 1f, "wind at $t")
            assertTrue(breezeStrengthAt(t) in 0.3f..1f, "breeze strength at $t")
        }
    }

    @Test
    fun noBranchEverTurnsFartherThanItsOwnLimit() {
        for (branch in OLIVE_BRANCHES) {
            val limit = branch.swayRadians * 1.8f
            for (t in moments) assertTrue(abs(swayAt(branch, t)) <= limit, "a branch turned past its limit at $t")
        }
    }

    @Test
    fun everyBranchReallyMovesOverTime() {
        for (branch in OLIVE_BRANCHES) {
            val angles = moments.map { swayAt(branch, it) }
            assertTrue(angles.max() - angles.min() > branch.swayRadians * 0.5f, "a branch hardly moves")
        }
    }

    @Test
    fun theSameMomentGivesTheSamePicture() {
        for (branch in OLIVE_BRANCHES) assertEquals(swayAt(branch, 12.5f), swayAt(branch, 12.5f))
        for (branch in OLIVE_BRANCHES) for (leaf in branch.leaves) assertEquals(flutterAt(leaf, 7f), flutterAt(leaf, 7f))
    }

    @Test
    fun theGroveComesInFromAllFourSides() {
        assertTrue(OLIVE_BRANCHES.any { it.anchorY < 0f }, "no branch from the top")
        assertTrue(OLIVE_BRANCHES.any { it.anchorY > 1f }, "no branch from the bottom")
        assertTrue(OLIVE_BRANCHES.any { it.anchorX < 0f }, "no branch from the left")
        assertTrue(OLIVE_BRANCHES.any { it.anchorX > 1f }, "no branch from the right")
    }
}
