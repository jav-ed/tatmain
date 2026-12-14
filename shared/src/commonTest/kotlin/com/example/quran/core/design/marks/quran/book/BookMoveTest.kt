package com.example.quran.core.design.marks.quran.book

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BookMoveTest {
    @Test
    fun theCoverIsClosedAndCenteredOnTheFirstFrame() {
        val pose = BookPose(0f)
        assertEquals(0f, pose.cover)
        assertEquals(26f, pose.shift)
        assertEquals(0f, pose.firstLeaf)
        assertEquals(0f, pose.secondLeaf)
        assertEquals(0f, pose.ribbon)
    }

    @Test
    fun theLeavesTrailTheCoverInOrderWithoutReversing() {
        var previous = BookPose(0f)
        for (frame in 1..300) {
            val pose = BookPose(frame / 60f)
            assertTrue(pose.cover in previous.cover..1f)
            assertTrue(pose.firstLeaf in previous.firstLeaf..pose.cover)
            assertTrue(pose.secondLeaf in previous.secondLeaf..pose.firstLeaf)
            assertTrue(pose.ribbon in previous.ribbon..1f)
            previous = pose
        }
        val turning = BookPose(1.95f)
        assertTrue(turning.firstLeaf > .5f && turning.secondLeaf < .5f)
        assertEquals(0f, turning.ribbon)
    }

    @Test
    fun theFinishedBookIsTheSameAfterTheClockStops() {
        for (time in listOf(BOOK_TOTAL_SECONDS, BOOK_TOTAL_SECONDS + 10f)) {
            val pose = BookPose(time)
            assertEquals(BOOK_TOTAL_SECONDS, pose.time)
            assertEquals(1f, pose.cover)
            assertEquals(1f, pose.firstLeaf)
            assertEquals(1f, pose.secondLeaf)
            assertEquals(1f, pose.ribbon)
            assertEquals(0f, pose.shift)
            assertEquals(0f, pose.settle)
        }
    }
}
