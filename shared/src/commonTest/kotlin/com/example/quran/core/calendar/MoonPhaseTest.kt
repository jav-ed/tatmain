package com.example.quran.core.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The mean moon of the home picture: new at its reference, full half a month later, growing in the first half and shrinking in the second, and never out of range before or after the reference. */
class MoonPhaseTest {
    // The new moon of 2000-01-06 at 18:14 UTC, the reference of the mean moon.
    private val newMoon = 947_182_440L
    private val day = 86_400L

    @Test
    fun theMoonIsNewAtItsReferenceAndGrowing() {
        val shape = MoonPhase.of(newMoon)
        assertEquals(0f, shape.lit, 0.001f)
        assertTrue(shape.waxing)
    }

    @Test
    fun theMoonIsFullHalfAMonthLaterAndShrinksFromThen() {
        val half = newMoon + (MoonPhase.SYNODIC_DAYS / 2 * day).toLong()
        assertEquals(1f, MoonPhase.of(half).lit, 0.001f)
        assertFalse(MoonPhase.of(half + day).waxing)
        assertTrue(MoonPhase.of(half - day).waxing)
    }

    @Test
    fun aQuarterOfAMonthIsAHalfLitMoonGrowingAndThreeQuartersIsAHalfLitMoonShrinking() {
        val quarter = newMoon + (MoonPhase.SYNODIC_DAYS / 4 * day).toLong()
        val threeQuarters = newMoon + (MoonPhase.SYNODIC_DAYS * 3 / 4 * day).toLong()
        assertEquals(0.5f, MoonPhase.of(quarter).lit, 0.01f)
        assertTrue(MoonPhase.of(quarter).waxing)
        assertEquals(0.5f, MoonPhase.of(threeQuarters).lit, 0.01f)
        assertFalse(MoonPhase.of(threeQuarters).waxing)
    }

    @Test
    fun theAgeStaysInsideOneMonthBeforeAndAfterTheReference() {
        for (offsetDays in listOf(-4000L, -40L, -1L, 0L, 1L, 29L, 30L, 12_345L)) {
            val age = MoonPhase.ageDays(newMoon + offsetDays * day)
            assertTrue(age >= 0 && age < MoonPhase.SYNODIC_DAYS, "age $age for an offset of $offsetDays days")
        }
    }

    @Test
    fun theLitShareGrowsAcrossTheFirstHalfOfTheMonth() {
        val shares = (0..14).map { MoonPhase.of(newMoon + it * day).lit }
        assertEquals(shares.sorted(), shares)
    }
}
