package com.example.quran.core.design.components.controls.seek.lens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The marks of the ruler of the lens. The numbers it prints are ayah numbers the reader steers by, so a number in the wrong place or a tick for a step that does not exist would mislead them
 * without any sign of it.
 */
class RulerTest {
    private val baqarahDpPerAyah = 312f / 285f

    @Test
    fun atTheFinestEveryAyahHasATickAndEveryFifthANumber() {
        val marks = Ruler.marks(position = 10f, dpPerStep = 14f, min = 1, max = 286, halfWidthDp = 164f)
        assertEquals(listOf(5, 10, 15, 20), marks.labels.map { it.step })
        assertEquals(listOf(-70f, 0f, 70f, 140f), marks.labels.map { it.offsetDp })
        assertEquals((1..21).toList(), marks.ticks.filter { !it.isEnd && it.level == 0 }.map { it.step })
        // The first ayah is the start of the surah: its end mark stands where its tick does, nothing stands before it.
        val ends = marks.ticks.filter { it.isEnd }
        assertEquals(listOf(1), ends.map { it.step })
        assertEquals(-126f, ends.single().offsetDp, 0.001f)
        assertTrue(marks.ticks.all { it.step >= 1 })
    }

    @Test
    fun onTheWholeBarTheRulerShowsTenthsAndANumberAtEachFiftieth() {
        val marks = Ruler.marks(position = 143f, dpPerStep = baqarahDpPerAyah, min = 1, max = 286, halfWidthDp = 164f)
        assertEquals(listOf(50, 100, 150, 200, 250), marks.labels.map { it.step })
        // Single ayat and pairs are about 1 and 2 dp apart: they would be a smear, so they are not there.
        assertTrue(marks.ticks.none { !it.isEnd && it.level <= 1 })
        assertTrue(marks.ticks.any { !it.isEnd && it.level == 3 && it.step == 140 && it.alpha == 1f })
        // Both ends of the surah are in sight and both are marked.
        assertEquals(listOf(1, 286), marks.ticks.filter { it.isEnd }.map { it.step })
    }

    @Test
    fun theLastAyahEndsTheRulerOnItsRightAndNothingStandsAfterIt() {
        val marks = Ruler.marks(position = 280f, dpPerStep = 14f, min = 1, max = 286, halfWidthDp = 164f)
        assertEquals(84f, marks.ticks.single { it.isEnd }.offsetDp, 0.001f)
        assertTrue(marks.ticks.all { it.step <= 286 })
        assertTrue(marks.labels.all { it.step <= 286 })
    }

    @Test
    fun aUnitFadesInBetweenFiveAndTenDpApart() {
        fun alphaOfTheTickOfTen(dpPerStep: Float) = Ruler.marks(10f, dpPerStep, 1, 286, 100f).ticks.firstOrNull { it.level == 0 && it.step == 10 }?.alpha
        assertNull(alphaOfTheTickOfTen(5f))
        assertEquals(0.5f, alphaOfTheTickOfTen(7.5f)!!, 0.0001f)
        assertEquals(1f, alphaOfTheTickOfTen(10f)!!, 0.0001f)
    }

    @Test
    fun theFinestUnitIsWhatTheEyeCanTellApart() {
        assertEquals(1, Ruler.finestUnit(14f))
        assertEquals(1, Ruler.finestUnit(8f))
        assertEquals(2, Ruler.finestUnit(7.9f))
        assertEquals(10, Ruler.finestUnit(baqarahDpPerAyah))
        assertEquals(1, Ruler.finestUnit(312f / 6f))
    }

    @Test
    fun aRulerWithoutRoomOrWithoutStepsIsAnError() {
        assertFailsWith<IllegalArgumentException> { Ruler.marks(1f, 0f, 1, 10, 100f) }
        assertFailsWith<IllegalArgumentException> { Ruler.marks(1f, 5f, 10, 1, 100f) }
    }
}
