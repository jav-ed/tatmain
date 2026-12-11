package com.example.quran.feature.reader.actions.bars

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The run of ayat being chosen in the reader (feature P1). */
class RangeSelectionTest {
    @Test
    fun theStartIsOneAyah() {
        val selection = RangeSelection(AyahRef(2, 5))
        assertEquals(SavedPassage(AyahRef(2, 5)), selection.passage)
        assertTrue(AyahRef(2, 5) in selection.range)
    }

    @Test
    fun theEndMayLieAfterOrBeforeTheStartAndTheRunIsInReadingOrder() {
        val after = RangeSelection(AyahRef(2, 5)).extendedTo(AyahRef(2, 9))!!
        assertEquals(SavedPassage(AyahRef(2, 5), AyahRef(2, 9)), after.passage)
        val before = RangeSelection(AyahRef(2, 5)).extendedTo(AyahRef(2, 2))!!
        assertEquals(SavedPassage(AyahRef(2, 2), AyahRef(2, 5)), before.passage)
    }

    @Test
    fun aLaterTapMovesTheEndAndKeepsTheStart() {
        val selection = RangeSelection(AyahRef(2, 5)).extendedTo(AyahRef(2, 9))!!.extendedTo(AyahRef(2, 7))!!
        assertEquals(SavedPassage(AyahRef(2, 5), AyahRef(2, 7)), selection.passage)
    }

    @Test
    fun aTapInAnotherSurahLeavesTheRunAlone() {
        assertNull(RangeSelection(AyahRef(2, 5)).extendedTo(AyahRef(3, 1)))
        assertFailsWith<IllegalArgumentException> { RangeSelection(AyahRef(2, 5), AyahRef(3, 1)) }
    }
}
