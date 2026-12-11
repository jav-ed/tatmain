package com.example.quran.core.design.marks.quran.book

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The move of the book is plain math (the numbers of `ink_Book.css`), so it is tested without drawing: the closed book it starts from, the open book it ends in, and the order between. */
class BookMoveTest {
    @Test
    fun itStartsAsTheClosedBookWithNothingWritten() {
        val pose = bookPoseAt(0f)
        assertEquals(0f, pose.pen)
        assertEquals(1f, pose.swing)
        assertEquals(24f, pose.slide)
        assertTrue(pose.outsideShown)
        assertFalse(pose.openShown)
        assertTrue(pose.written.all { it == 0f })
        assertEquals(0f, pose.ribbon)
    }

    @Test
    fun itEndsAsTheOpenBookAtItsFirstPage() {
        val pose = bookPoseAt(BOOK_TOTAL_SECONDS)
        assertEquals(1f, pose.pen)
        assertEquals(-1f, pose.swing)
        assertEquals(0f, pose.slide)
        assertEquals(0f, pose.thump)
        assertFalse(pose.outsideShown)
        assertTrue(pose.openShown)
        assertTrue(pose.written.all { it == 1f })
        assertTrue(pose.tintOpacity.all { it == 0f }, "the tint has faded when the last line is done")
        assertEquals(1f, pose.ribbon)
        assertEquals(bookPoseAt(BOOK_TOTAL_SECONDS + 10f).swing, pose.swing, "a later moment is the same picture")
    }

    @Test
    fun theFacesSwapWhenTheCoverIsEdgeOnAndTheLinesAreWrittenOneAfterTheOther() {
        val edgeOn = BOOK_PEN_SECONDS + (1 + 7) / 12f
        assertTrue(bookPoseAt(edgeOn - 0.01f).outsideShown)
        assertTrue(bookPoseAt(edgeOn + 0.01f).openShown)
        val during = bookPoseAt(BOOK_PEN_SECONDS + 1.6f)
        for (line in 1 until BOOK_LINE_COUNT) assertTrue(during.written[line - 1] >= during.written[line], "line $line is written after the one above it")
    }
}
