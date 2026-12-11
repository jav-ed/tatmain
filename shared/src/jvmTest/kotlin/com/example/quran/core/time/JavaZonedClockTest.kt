package com.example.quran.core.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The clock of the Java platforms against the real time zone database: daylight saving, zones that do not exist, a frozen moment. */
class JavaZonedClockTest {
    private val clock = JavaZonedClock { 1_780_000_000L }

    @Test
    fun theMomentIsTheOneGivenAndTheDeviceZoneIsAKnownOne() {
        assertEquals(1_780_000_000L, clock.nowUtcSeconds())
        assertTrue(clock.isKnown(clock.deviceZoneId), "the device zone '${clock.deviceZoneId}' is not known")
    }

    @Test
    fun londonIsAnHourAheadInSummerAndNotInWinter() {
        val july = CalendarDay(2026, 7, 1).startUtcSeconds + 12 * 3600
        val january = CalendarDay(2026, 1, 1).startUtcSeconds + 12 * 3600
        assertEquals(3600, clock.offsetSeconds("Europe/London", july))
        assertEquals(0, clock.offsetSeconds("Europe/London", january))
    }

    @Test
    fun theTurnOfTheClockIsFoundAtTheMomentItHappens() {
        // Europe/London goes to summer time at 01:00 UTC on 29 March 2026.
        val change = CalendarDay(2026, 3, 29).startUtcSeconds + 3600
        assertEquals(0, clock.offsetSeconds("Europe/London", change - 1))
        assertEquals(3600, clock.offsetSeconds("Europe/London", change))
    }

    @Test
    fun riyadhAndMakkahShareTheClockOfSaudiArabiaAllYear() {
        assertEquals(3 * 3600, clock.offsetSeconds("Asia/Riyadh", CalendarDay(2026, 1, 1).startUtcSeconds))
        assertEquals(3 * 3600, clock.offsetSeconds("Asia/Riyadh", CalendarDay(2026, 7, 1).startUtcSeconds))
    }

    @Test
    fun aZoneThatDoesNotExistStopsInsteadOfBecomingGmt() {
        assertFalse(clock.isKnown("Asia/Nowhere"))
        val error = assertFailsWith<IllegalArgumentException> { clock.offsetSeconds("Asia/Nowhere", 0) }
        assertTrue("'Asia/Nowhere'" in error.message!! && "Asia/Riyadh" in error.message!!, error.message)
    }

    @Test
    fun theDayAtAPlaceFollowsItsOwnClock() {
        // 22:00 UTC on 8 October is already 9 October in Riyadh.
        val utc = CalendarDay(2026, 10, 8).startUtcSeconds + 22 * 3600
        assertEquals(CalendarDay(2026, 10, 9), clock.dayAt("Asia/Riyadh", utc))
        assertEquals(CalendarDay(2026, 10, 8), clock.dayAt("Europe/London", utc - 3 * 3600))
        assertEquals(1 * 3600, clock.secondOfDayAt("Asia/Riyadh", utc))
    }
}
