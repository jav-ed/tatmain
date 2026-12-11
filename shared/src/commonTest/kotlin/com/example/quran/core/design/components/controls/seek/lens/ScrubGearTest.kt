package com.example.quran.core.design.components.controls.seek.lens

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The steering rule of a seek bar with many steps, in the numbers of the player: the track of the bar is 312 dp (a 328 dp bar less its 16 dp thumb), so the 285 steps of Al-Baqarah are a little over 1 dp each
 * and the 6 steps of Al-Fatihah are 52 dp each. If this rule is wrong a finger cannot land on the ayah it wants, and nothing on the screen says why.
 */
class ScrubGearTest {
    private val baqarahDpPerAyah = 312f / 285f
    private val yaSinDpPerAyah = 312f / 82f
    private val fatihahDpPerAyah = 312f / 6f

    @Test
    fun theFingerSteersTheWholeSurahOnTheBarAndTheFinestFromTheRulerUp() {
        assertEquals(0f, ScrubGear.zoom(0f), 0.0001f)
        assertEquals(0f, ScrubGear.zoom(-30f), 0.0001f)
        // The wobble of the thumb changes nothing.
        assertEquals(0f, ScrubGear.zoom(ScrubGear.DEAD_DP), 0.0001f)
        assertEquals(1f, ScrubGear.zoom(ScrubGear.FULL_DP), 0.0001f)
        assertEquals(1f, ScrubGear.zoom(300f), 0.0001f)
        // Eased: halfway up is halfway in, and a finger on its way up never meets a step back.
        assertEquals(0.5f, ScrubGear.zoom((ScrubGear.DEAD_DP + ScrubGear.FULL_DP) / 2f), 0.0001f)
        var before = 0f
        for (lift in 0..70) {
            val zoom = ScrubGear.zoom(lift.toFloat())
            assertTrue(zoom >= before, "the zoom went back from $before to $zoom at a lift of $lift dp")
            before = zoom
        }
    }

    @Test
    fun aStepIsTheBarsOwnOnTheBarAndOneTickOfTheRulerAtTheFinest() {
        assertEquals(baqarahDpPerAyah, ScrubGear.dpPerStep(0f, baqarahDpPerAyah), 0.0001f)
        assertEquals(ScrubGear.FINEST_DP_PER_STEP, ScrubGear.dpPerStep(1f, baqarahDpPerAyah), 0.001f)
        // The middle is the geometric mean: twice as fine looks the same everywhere on the way.
        assertEquals(sqrt(baqarahDpPerAyah * ScrubGear.FINEST_DP_PER_STEP), ScrubGear.dpPerStep(0.5f, baqarahDpPerAyah), 0.001f)
        // A zoom outside 0 to 1 is held to it.
        assertEquals(ScrubGear.FINEST_DP_PER_STEP, ScrubGear.dpPerStep(3f, baqarahDpPerAyah), 0.001f)
        assertEquals(baqarahDpPerAyah, ScrubGear.dpPerStep(-1f, baqarahDpPerAyah), 0.0001f)
    }

    @Test
    fun aShortSurahHasNoZoomAndKeepsItsOwnStep() {
        assertTrue(ScrubGear.canZoom(baqarahDpPerAyah))
        assertTrue(ScrubGear.canZoom(yaSinDpPerAyah))
        assertFalse(ScrubGear.canZoom(fatihahDpPerAyah))
        assertEquals(fatihahDpPerAyah, ScrubGear.dpPerStep(1f, fatihahDpPerAyah), 0.0001f)
        // The edge: a zoom needs the finest to be MIN_ZOOM_FACTOR times finer than the bar.
        val edge = ScrubGear.FINEST_DP_PER_STEP / ScrubGear.MIN_ZOOM_FACTOR
        assertTrue(ScrubGear.canZoom(edge))
        assertFalse(ScrubGear.canZoom(edge + 0.01f))
    }

    @Test
    fun aFingerAcrossTheBarStillGoesFromTheFirstAyahToTheLast() {
        // On the bar the new rule is the old one: nothing was lost for the finger that wants the far end.
        assertEquals(286f, ScrubGear.move(1f, 312f, 0f, baqarahDpPerAyah, 1, 286), 0.01f)
        assertEquals(1f, ScrubGear.move(286f, -312f, 0f, baqarahDpPerAyah, 1, 286), 0.01f)
    }

    @Test
    fun fromTheFirstToTheTenthAyahIsNineTicksOfTheRuler() {
        // The case that started it: at the finest, nine ayat are nine ticks of 14 dp, a hand's width of 126 dp, and the finger lands on ayah 10 and not near it.
        val ten = ScrubGear.move(1f, 9 * ScrubGear.FINEST_DP_PER_STEP, ScrubGear.FULL_DP, baqarahDpPerAyah, 1, 286)
        assertEquals(10f, ten, 0.001f)
    }

    @Test
    fun movesAddUpAtEachHeightAndStayInsideTheSurah() {
        // Half of a move and then the other half at one height are the whole move: a drag is carried on step by step.
        val whole = ScrubGear.move(20f, 100f, 40f, baqarahDpPerAyah, 1, 286)
        val halves = ScrubGear.move(ScrubGear.move(20f, 60f, 40f, baqarahDpPerAyah, 1, 286), 40f, 40f, baqarahDpPerAyah, 1, 286)
        assertEquals(whole, halves, 0.001f)
        // The ends are ends, whichever way and however far the finger goes.
        assertEquals(1f, ScrubGear.move(2f, -5000f, 0f, baqarahDpPerAyah, 1, 286), 0.0001f)
        assertEquals(286f, ScrubGear.move(285f, 5000f, ScrubGear.FULL_DP, baqarahDpPerAyah, 1, 286), 0.0001f)
    }

    @Test
    fun aBarWithoutRoomForItsStepsIsAnError() {
        assertFailsWith<IllegalArgumentException> { ScrubGear.dpPerStep(0f, 0f) }
    }
}
