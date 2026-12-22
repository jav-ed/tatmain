package com.example.quran.core.design.marks

import androidx.compose.ui.geometry.Offset
import com.example.quran.core.design.marks.drawings.bar
import com.example.quran.core.design.marks.drawings.leaf
import com.example.quran.core.design.marks.drawings.polygon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MarksTest {
    @Test
    fun aCrescentIsBiggerThanNothingAndSmallerThanItsMoon() {
        val moon = crescent(Offset(50f, 50f), 20f).getBounds()
        assertTrue(moon.width > 0f && moon.width <= 40.01f, "The crescent is at most as wide as its moon, got ${moon.width}")
        assertTrue(moon.height > 0f && moon.height <= 40.01f, "The crescent is at most as high as its moon, got ${moon.height}")
        assertTrue(assertFailsWith<IllegalArgumentException> { crescent(Offset.Zero, 0f) }.message!!.contains("radius"))
    }

    @Test
    fun everyMarkStaysInItsFrameHasPartsAndShowsSomethingInTheFullColour() {
        for (kind in MarkKind.entries) {
            val mark = markOf(kind)
            assertTrue(mark.parts.isNotEmpty(), "$kind has no parts")
            for (part in mark.parts) {
                val bounds = part.path.getBounds()
                val margin = (part.stroke ?: 0f) / 2
                assertTrue(bounds.left - margin >= -0.5f && bounds.top - margin >= -0.5f, "$kind has a part that starts outside its frame: $bounds")
                assertTrue(bounds.right + margin <= MARK_FRAME + 0.5f && bounds.bottom + margin <= MARK_FRAME + 0.5f, "$kind has a part that ends outside its frame: $bounds")
            }
            assertTrue(mark.parts.any { it.tone == MarkTone.Strong }, "$kind has nothing in the full colour")
        }
    }

    @Test
    fun everyMarkFillsMostOfItsFrameSoTheyLookAlikeInSize() {
        for (kind in MarkKind.entries) {
            val bounds = markOf(kind).parts.map { it.path.getBounds() }
            val width = bounds.maxOf { it.right } - bounds.minOf { it.left }
            val height = bounds.maxOf { it.bottom } - bounds.minOf { it.top }
            assertTrue(maxOf(width, height) >= 0.6f * MARK_FRAME, "$kind is too small in its frame: $width by $height")
        }
    }

    @Test
    fun theMarksAreTheEightOfTheOwnersFamiliesAndNoneIsABuildingOtherThanTheKaaba() {
        assertEquals(
            listOf("QuranOnItsStand", "Kaaba", "Moon", "Rosette", "Honeycomb", "OliveBranch", "DatePalm", "EarOfGrain"),
            MarkKind.entries.map { it.name },
        )
    }

    @Test
    fun theShapesNeedWhatTheyAreDrawnFrom() {
        assertTrue(assertFailsWith<IllegalArgumentException> { polygon(0f to 0f, 1f to 1f) }.message!!.contains("three"))
        assertTrue(assertFailsWith<IllegalArgumentException> { bar(Offset.Zero, Offset.Zero, 2f) }.message!!.contains("different"))
        assertTrue(assertFailsWith<IllegalArgumentException> { leaf(Offset.Zero, Offset.Zero, 2f) }.message!!.contains("differ"))
    }
}
