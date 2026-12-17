package com.example.quran.core.design.scene.time

import kotlin.test.Test
import kotlin.test.assertEquals

/** The hour a painted landscape is lit in: each prayer time at its designer's hour, the moments between interpolated, the night wrapping past midnight. */
class PaintedHourTest {
    // A day at a place whose clock is UTC: Fajr 04:30, sunrise 06:10, Dhuhr 12:20, Asr 15:40, Maghrib 18:30, Isha 20:00.
    private val times = DayTimes(0, hm(4, 30), hm(6, 10), hm(12, 20), hm(15, 40), hm(18, 30), hm(20, 0))

    @Test
    fun prayerTimesStandAtTheirHours() {
        assertEquals(5f, paintedHour(times, times.fajr), 1e-4f)
        assertEquals(6f, paintedHour(times, times.sunrise), 1e-4f)
        assertEquals(12f, paintedHour(times, times.dhuhr), 1e-4f)
        assertEquals(15.5f, paintedHour(times, times.asr), 1e-4f)
        assertEquals(18f, paintedHour(times, times.maghrib), 1e-4f)
        assertEquals(19.5f, paintedHour(times, times.isha), 1e-4f)
    }

    @Test
    fun theNightRunsPastMidnightIntoTheNextFajr() {
        // Isha 20:00 to the next Fajr 04:30 is 8.5 h mapped onto 19.5 → 29 (9.5 h): its middle, 00:15, is hour 24.25, so 0.25 after the wrap.
        assertEquals(0.25f, paintedHour(times, hm(24, 15)), 1e-3f)
        // The same moment counted from the day before Fajr lands on the same hour.
        assertEquals(0.25f, paintedHour(times, hm(0, 15)), 1e-3f)
        assertEquals(5f, paintedHour(times, times.fajr + SECONDS_PER_DAY), 1e-4f)
    }

    private fun hm(hours: Int, minutes: Int) = hours * 3600L + minutes * 60L
}
