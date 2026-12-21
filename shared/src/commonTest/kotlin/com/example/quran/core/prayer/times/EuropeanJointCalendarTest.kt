package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Diyanet, Europe against Diyanet's own yearly tables (DiyanetTables.kt), every seventh day of the year and 21 June, from 48° to 59° north. The summer rule of the joint
 * calendar is our reading of its criteria, so these tables are the only proof that the reading is right: a change to EuropeanJointCalendar.kt that moves a time shows here.
 */
class EuropeanJointCalendarTest {
    private val parameters = CalculationMethod.DiyanetEurope.parameters

    @Test
    fun everyTimeOfDiyanetsTablesIsMetWithinAMinuteOrTwo() {
        val misses = mutableListOf<String>()
        for (table in DIYANET_TABLES) {
            val place = Coordinates(table.latitude, table.longitude)
            for (line in table.rows.lines().map { it.trim() }.filter { it.isNotEmpty() }) {
                val cells = line.split(" ")
                val day = CalendarDay(DIYANET_YEAR, cells[0].take(2).toInt(), cells[0].drop(2).toInt())
                val times = PrayerTimes(place, day, parameters)
                val ours = listOf(times.fajr, times.sunrise, times.dhuhr, times.asr, times.maghrib, times.isha).map { wallMinute(it, day) }
                val theirs = cells.drop(1).map { it.substringBefore(':').toInt() * 60 + it.substringAfter(':').toInt() }
                for (i in NAMES.indices) {
                    val off = ours[i] - theirs[i]
                    if (kotlin.math.abs(off) > table.toleranceMinutes) misses += "${table.city} $day ${NAMES[i]}: ours ${clock(ours[i])}, Diyanet ${cells[i + 1]} ($off min)"
                }
            }
        }
        assertEquals(emptyList(), misses, "times of Diyanet, Europe that differ from Diyanet's table by more than the city's tolerance")
    }

    @Test
    fun aPlaceAbove60DegreesNorthHasNoTimesAndSaysWhy() {
        val stop = assertFailsWith<PrayerTimesUnavailable> { PrayerTimes(Coordinates(63.43, 10.395), CalendarDay(DIYANET_YEAR, 6, 21), parameters) }
        assertTrue("60° north" in stop.reason, stop.reason)
    }

    // Central European time: summer time from the last Sunday of March to the last Sunday of October, at 01:00 UTC both times.
    private fun wallMinute(utcSeconds: Long, day: CalendarDay): Int {
        val summer = utcSeconds >= lastSunday(day.year, 3).startUtcSeconds + 3600 && utcSeconds < lastSunday(day.year, 10).startUtcSeconds + 3600
        val local = utcSeconds + (if (summer) 2 else 1) * 3600
        return (local.mod(86_400L) / 60).toInt()
    }

    private fun lastSunday(year: Int, month: Int): CalendarDay = (31 downTo 25).map { CalendarDay(year, month, it) }.first { it.dayOfWeek == 7 }

    private fun clock(minute: Int) = "${(minute / 60).toString().padStart(2, '0')}:${(minute % 60).toString().padStart(2, '0')}"

    private companion object {
        val NAMES = listOf("Fajr", "sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
    }
}
