package com.example.quran.core.design.marks.emblems

import androidx.compose.ui.geometry.Offset
import com.example.quran.core.design.marks.MARK_FRAME
import com.example.quran.core.design.marks.MarkTone
import com.example.quran.core.design.marks.drawings.arc
import com.example.quran.core.design.marks.drawings.ellipse
import com.example.quran.core.design.marks.drawings.line
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EmblemsTest {
    @Test
    fun theNineEmblemsAreTheOnesOfTheDuasInTheOrderOfTheirPage() {
        assertEquals(
            listOf("OpenHands", "OliveBranch", "Moon", "Honeycomb", "Rain", "Lantern", "DatePalm", "EarOfGrain", "Horizon"),
            EmblemKind.entries.map { it.name },
        )
    }

    @Test
    fun everyEmblemStaysInItsFrameHasPartsAndShowsSomethingInTheFullColour() {
        for (kind in EmblemKind.entries) {
            val mark = emblemMark(kind)
            assertTrue(mark.parts.isNotEmpty(), "$kind has no parts")
            for (part in mark.parts) {
                val bounds = part.bounds
                val margin = (part.stroke ?: 0f) / 2
                assertTrue(bounds.left - margin >= -0.5f && bounds.top - margin >= -0.5f, "$kind has a part that starts outside its frame: $bounds")
                assertTrue(bounds.right + margin <= MARK_FRAME + 0.5f && bounds.bottom + margin <= MARK_FRAME + 0.5f, "$kind has a part that ends outside its frame: $bounds")
            }
            assertTrue(mark.parts.any { it.tone == MarkTone.Strong }, "$kind has nothing in the full colour")
        }
    }

    @Test
    fun everyEmblemFillsMostOfItsFrameSoTheyLookAlikeInSize() {
        for (kind in EmblemKind.entries) {
            val bounds = emblemMark(kind).parts.map { it.bounds }
            val width = bounds.maxOf { it.right } - bounds.minOf { it.left }
            val height = bounds.maxOf { it.bottom } - bounds.minOf { it.top }
            assertTrue(maxOf(width, height) >= 0.6f * MARK_FRAME, "$kind is too small in its frame: $width by $height")
        }
    }

    @Test
    fun everyStrokedPartCanBeDrawnOnBecauseItHasALength() {
        for (kind in EmblemKind.entries) {
            for (part in emblemMark(kind).parts.filter { it.stroke != null }) {
                assertTrue(part.length > 0f, "$kind has a stroked part with no length: ${part.bounds}")
            }
        }
    }

    @Test
    fun theNewShapesNeedWhatTheyAreDrawnFrom() {
        assertTrue(assertFailsWith<IllegalArgumentException> { line(Offset.Zero, Offset.Zero) }.message!!.contains("different"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ellipse(Offset.Zero, 0f, 3f) }.message!!.contains("radii"))
        assertTrue(assertFailsWith<IllegalArgumentException> { arc(Offset.Zero, 0f, 0f, 90f) }.message!!.contains("radius"))
    }
}
