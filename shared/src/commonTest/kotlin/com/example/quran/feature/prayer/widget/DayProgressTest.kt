package com.example.quran.feature.prayer.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The gold line of the prayer times widget. Its edges (before Fajr, after Isha) come once a day, so a mistake there is not seen while building.
class DayProgressTest {
    private val midnight = 1_900_022_400L
    private fun at(hour: Int, minute: Int = 0) = midnight + hour * 3600L + minute * 60L
    private val times = listOf(at(6), at(8), at(12), at(14), at(16), at(18))

    @Test fun theLineMovesOnBetweenTwoTimes() {
        val start = dayProgress(times, at(14), null)
        val half = dayProgress(times, at(15), null)
        assertEquals(3 to 0f, start.reached to start.share)
        assertEquals(3 to .5f, half.reached to half.share)
        assertTrue(dayProgress(times, at(15, 59), null).share < 1f)
        assertEquals(4, dayProgress(times, at(16), null).reached)
    }

    @Test fun theNightLeadsFromIshaToFajr() {
        // Isha 18:00, Fajr 06:00: midnight is half of the way from either side of the date.
        val evening = dayProgress(times, at(24), at(30))
        val night = dayProgress(times, at(0), null)
        assertEquals(-1 to .5f, evening.reached to evening.share)
        assertEquals(-1 to .5f, night.reached to night.share)
        assertEquals(45 * 60L, night.stepSeconds)
    }

    @Test fun sunriseDoesNotEndTheWayToDhuhr() {
        val before = dayProgress(times, at(7), null)
        val after = dayProgress(times, at(9), null)
        assertEquals(.5f to 1 / 6f, before.share to before.prayerShare)
        assertEquals(.25f to .5f, after.share to after.prayerShare)
    }

    @Test fun aShortWayIsNotDrawnMoreOftenThanEveryTenMinutes() =
        assertEquals(600L, dayProgress(times, at(15), null).stepSeconds)
}
