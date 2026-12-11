package com.example.quran.core.design.gestures

import kotlin.test.Test
import kotlin.test.assertEquals

/** The geometry of a finger: which way it goes and how far a movement goes along a way, the one rule that serves the way in and the way back of every swipe view. */
class FingerDirectionTest {
    @Test
    fun theLongerWayOfTheFingerChoosesTheDirectionAndATieGoesToTheVerticalOne() {
        assertEquals(FingerDirection.Right, FingerDirection.of(30f, -10f))
        assertEquals(FingerDirection.Left, FingerDirection.of(-30f, 10f))
        assertEquals(FingerDirection.Up, FingerDirection.of(10f, -30f))
        assertEquals(FingerDirection.Down, FingerDirection.of(10f, 30f))
        assertEquals(FingerDirection.Up, FingerDirection.of(20f, -20f))
    }

    @Test
    fun aMovementGoesAlongAWayByThePartOfItThatPointsThere() {
        assertEquals(40f, FingerDirection.Up.along(5f, -40f))
        assertEquals(40f, FingerDirection.Down.along(5f, 40f))
        assertEquals(40f, FingerDirection.Right.along(40f, 5f))
        assertEquals(40f, FingerDirection.Left.along(-40f, 5f))
        // Back is the same number with the other sign, which is what makes the way back the opposite of the way in.
        assertEquals(-40f, FingerDirection.Up.along(5f, 40f))
        // A movement across the way goes nowhere along it (a tolerance, because the sign of a zero is not the point).
        assertEquals(0f, FingerDirection.Up.along(40f, 0f), 0.001f)
    }
}
