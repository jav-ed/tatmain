package com.example.quran.core.design.marks

import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.emblemMark
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class MarkWakeTest {
    private val moving = Wake.entries - Wake.None

    // The parts that move the same way follow each other, so an order past the last part of any emblem is tried too.
    private val orders = 0..9

    private fun WakeFrame.isAtRest() = abs(degrees) < REST && abs(scaleX - 1f) < REST && abs(scaleY - 1f) < REST && abs(shiftY) < REST

    // Far enough off rest to be seen in the 100 wide frame of a mark: a degree, two in a hundred of its size, a unit down.
    private fun WakeFrame.isSeen() = abs(degrees) >= 1f || abs(scaleX - 1f) >= 0.02f || abs(scaleY - 1f) >= 0.02f || abs(shiftY) >= 1f

    private fun WakeFrame.describe() = "turn $degrees, scale $scaleX by $scaleY, shift $shiftY"

    @Test
    fun everyWakeBeginsAndEndsAtRestSoNothingJumpsWhenItStartsOrStops() {
        for (wake in Wake.entries) for (order in orders) for (progress in listOf(0f, 1f, -0.5f, 1.5f)) {
            val frame = wakeFrame(wake, progress, order)
            assertTrue(frame.isAtRest(), "$wake (part $order) is not at rest at $progress: ${frame.describe()}")
        }
    }

    @Test
    fun aMovingWakeIsSeenAtSomeMomentAndTheWakeOfNothingNever() {
        for (wake in moving) for (order in orders) {
            assertTrue((1..99).any { wakeFrame(wake, it / 100f, order).isSeen() }, "$wake (part $order) never moves enough to be seen")
        }
        for (order in orders) for (step in 0..100) {
            assertTrue(wakeFrame(Wake.None, step / 100f, order).isAtRest(), "A part with no wake moved at ${step / 100f}")
        }
    }

    @Test
    fun everyWakeMovesSmoothlyWithNoJumpFromOneFrameToTheNext() {
        // A step is 1/240 of the run (4.6 ms), a quarter of a frame of the phone: what moves further than this in one step has jumped.
        val steps = 240
        for (wake in moving) for (order in orders) {
            var before = wakeFrame(wake, 0f, order)
            for (step in 1..steps) {
                val now = wakeFrame(wake, step / steps.toFloat(), order)
                val where = "$wake (part $order) at $step of $steps"
                assertTrue(abs(now.degrees - before.degrees) < 1f, "$where turned too far in one step")
                assertTrue(abs(now.scaleX - before.scaleX) < 0.03f && abs(now.scaleY - before.scaleY) < 0.03f, "$where stretched too far in one step")
                assertTrue(abs(now.shiftY - before.shiftY) < 0.3f, "$where fell too far in one step")
                before = now
            }
        }
    }

    @Test
    fun theLeavesOfOneBranchDoNotMoveInStep() {
        for (wake in listOf(Wake.Sway, Wake.Flicker, Wake.Spread, Wake.Pulse, Wake.Shine)) {
            val apart = (10..90).any { step ->
                val first = wakeFrame(wake, step / 100f, 0)
                val fourth = wakeFrame(wake, step / 100f, 3)
                abs(first.degrees - fourth.degrees) >= 0.5f || abs(first.scaleX - fourth.scaleX) >= 0.01f || abs(first.scaleY - fourth.scaleY) >= 0.01f
            }
            assertTrue(apart, "$wake moves the first and the fourth part in step")
        }
    }

    @Test
    fun everyEmblemHasAPartThatWakesAndEveryTurningPartTurnsAboutAPointInsideItsFrame() {
        for (kind in EmblemKind.entries) {
            val parts = emblemMark(kind).parts
            assertTrue(parts.any { it.wake != Wake.None }, "$kind has nothing that moves when it wakes")
            for (part in parts.filter { it.pivot != null }) {
                val pivot = part.pivot!!
                assertTrue(pivot.x in 0f..MARK_FRAME && pivot.y in 0f..MARK_FRAME, "$kind has a part that turns about a point outside its frame: $pivot")
            }
        }
    }

    private companion object {
        const val REST = 1e-4f
    }
}
