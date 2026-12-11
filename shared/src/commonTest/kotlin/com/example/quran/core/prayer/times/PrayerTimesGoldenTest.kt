package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.CalculationParameters
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.Rounding
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The regression grid of the prayer times: the six times in UTC that Adhan's own code gives (MIT licence, so its output may be kept here) for places and methods that
 * reach every branch: the nearest minute, rounding up (Singapore), no rounding, both madhabs, the three high latitude rules, the Moonsighting Committee in all three
 * shafaqs and above 55 degrees north, the southern half of the year, both sides of the date line and a leap day. It is made by `Code/Development/Prayer_Check`
 * (`--args=golden`), which also proved on 5.9 million combinations that our port gives the same seconds as Adhan. It checks that the port still does.
 * It is not a check of the prayer times against the sky: that is the official timetables, an open task of Project_Manag/Docs/Investigation/Libraries/Azan/linker_Azan_Libraries.md.
 */
class PrayerTimesGoldenTest {
    private fun golden(name: String, latitude: Double, longitude: Double, day: CalendarDay, parameters: CalculationParameters, expected: String): Pair<String, () -> Unit> = name to {
        val times = PrayerTimes(Coordinates(latitude, longitude), day, parameters)
        val actual = listOf(times.fajr, times.sunrise, times.dhuhr, times.asr, times.maghrib, times.isha).joinToString(" ") { utcIso(it) }
        assertEquals(expected, actual, "$name on $day with ${parameters.method.displayName}")
    }

    @Test
    fun everyCaseOfTheGridGivesTheSecondsOfAdhan() {
        val cases = listOf(
            golden("Makkah", 21.4225, 39.8262, CalendarDay(2026, 3, 21), CalculationMethod.UmmAlQura.parameters,
                "2026-03-21T02:08:00Z 2026-03-21T03:24:00Z 2026-03-21T09:28:00Z 2026-03-21T12:53:00Z 2026-03-21T15:32:00Z 2026-03-21T17:02:00Z"),
            golden("Makkah", 21.4225, 39.8262, CalendarDay(2026, 6, 21), CalculationMethod.UmmAlQura.parameters,
                "2026-06-21T01:11:00Z 2026-06-21T02:39:00Z 2026-06-21T09:22:00Z 2026-06-21T12:42:00Z 2026-06-21T16:06:00Z 2026-06-21T17:36:00Z"),
            golden("Makkah", 21.4225, 39.8262, CalendarDay(2026, 12, 21), CalculationMethod.UmmAlQura.parameters.copy(rounding = Rounding.NONE),
                "2026-12-21T02:32:05Z 2026-12-21T03:53:48Z 2026-12-21T09:18:42Z 2026-12-21T12:22:46Z 2026-12-21T14:43:36Z 2026-12-21T16:13:36Z"),
            golden("Cairo", 30.0444, 31.2357, CalendarDay(2026, 3, 21), CalculationMethod.Egyptian.parameters,
                "2026-03-21T02:31:00Z 2026-03-21T03:58:00Z 2026-03-21T10:03:00Z 2026-03-21T13:30:00Z 2026-03-21T16:07:00Z 2026-03-21T17:25:00Z"),
            golden("Cairo", 30.0444, 31.2357, CalendarDay(2026, 9, 5), CalculationMethod.Egyptian.parameters.copy(madhab = Madhab.HANAFI),
                "2026-09-05T02:05:00Z 2026-09-05T03:34:00Z 2026-09-05T09:55:00Z 2026-09-05T14:25:00Z 2026-09-05T16:13:00Z 2026-09-05T17:32:00Z"),
            golden("Jakarta", -6.2088, 106.8456, CalendarDay(2026, 3, 21), CalculationMethod.MuslimWorldLeague.parameters,
                "2026-03-20T21:48:00Z 2026-03-20T22:57:00Z 2026-03-21T05:01:00Z 2026-03-21T08:10:00Z 2026-03-21T11:03:00Z 2026-03-21T12:08:00Z"),
            golden("Jakarta", -6.2088, 106.8456, CalendarDay(2026, 6, 21), CalculationMethod.MuslimWorldLeague.parameters.copy(madhab = Madhab.HANAFI),
                "2026-06-20T21:46:00Z 2026-06-20T23:01:00Z 2026-06-21T04:55:00Z 2026-06-21T09:09:00Z 2026-06-21T10:47:00Z 2026-06-21T11:58:00Z"),
            golden("Sydney", -33.8688, 151.2093, CalendarDay(2026, 6, 21), CalculationMethod.Karachi.parameters,
                "2026-06-20T19:31:00Z 2026-06-20T21:00:00Z 2026-06-21T01:58:00Z 2026-06-21T04:36:00Z 2026-06-21T06:54:00Z 2026-06-21T08:23:00Z"),
            golden("Sydney", -33.8688, 151.2093, CalendarDay(2026, 12, 21), CalculationMethod.Karachi.parameters,
                "2026-12-20T16:56:00Z 2026-12-20T18:41:00Z 2026-12-21T01:54:00Z 2026-12-21T05:38:00Z 2026-12-21T09:05:00Z 2026-12-21T10:50:00Z"),
            golden("NewYork", 40.7128, -74.006, CalendarDay(2026, 3, 21), CalculationMethod.NorthAmerica.parameters,
                "2026-03-21T09:42:00Z 2026-03-21T10:58:00Z 2026-03-21T17:04:00Z 2026-03-21T20:30:00Z 2026-03-21T23:09:00Z 2026-03-22T00:25:00Z"),
            golden("NewYork", 40.7128, -74.006, CalendarDay(2026, 11, 1), CalculationMethod.NorthAmerica.parameters,
                "2026-11-01T10:10:00Z 2026-11-01T11:26:00Z 2026-11-01T16:41:00Z 2026-11-01T19:28:00Z 2026-11-01T21:52:00Z 2026-11-01T23:09:00Z"),
            golden("Istanbul", 41.0082, 28.9784, CalendarDay(2026, 6, 21), CalculationMethod.Turkey.parameters,
                "2026-06-21T00:24:00Z 2026-06-21T02:25:00Z 2026-06-21T10:11:00Z 2026-06-21T14:11:00Z 2026-06-21T17:47:00Z 2026-06-21T19:38:00Z"),
            golden("Singapore", 1.3521, 103.8198, CalendarDay(2026, 3, 21), CalculationMethod.Singapore.parameters,
                "2026-03-20T21:53:00Z 2026-03-20T23:09:00Z 2026-03-21T05:13:00Z 2026-03-21T08:15:00Z 2026-03-21T11:16:00Z 2026-03-21T12:24:00Z"),
            golden("Dubai", 25.2048, 55.2708, CalendarDay(2026, 9, 23), CalculationMethod.Dubai.parameters,
                "2026-09-23T00:51:00Z 2026-09-23T02:05:00Z 2026-09-23T08:14:00Z 2026-09-23T11:40:00Z 2026-09-23T14:17:00Z 2026-09-23T15:31:00Z"),
            golden("Kuwait", 29.3759, 47.9774, CalendarDay(2026, 1, 15), CalculationMethod.Kuwait.parameters,
                "2026-01-15T02:20:00Z 2026-01-15T03:43:00Z 2026-01-15T08:57:00Z 2026-01-15T11:52:00Z 2026-01-15T14:12:00Z 2026-01-15T15:33:00Z"),
            golden("Doha", 25.2854, 51.531, CalendarDay(2026, 1, 15), CalculationMethod.Qatar.parameters,
                "2026-01-15T02:01:00Z 2026-01-15T03:21:00Z 2026-01-15T08:43:00Z 2026-01-15T11:45:00Z 2026-01-15T14:05:00Z 2026-01-15T15:35:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 6, 21), CalculationMethod.MuslimWorldLeague.parameters,
                "2026-06-21T02:40:00Z 2026-06-21T03:43:00Z 2026-06-21T12:03:00Z 2026-06-21T16:25:00Z 2026-06-21T20:22:00Z 2026-06-21T21:25:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 6, 21), CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT),
                "2026-06-21T00:02:00Z 2026-06-21T03:43:00Z 2026-06-21T12:03:00Z 2026-06-21T16:25:00Z 2026-06-21T20:22:00Z 2026-06-22T00:02:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 6, 21), CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE),
                "2026-06-21T01:31:00Z 2026-06-21T03:43:00Z 2026-06-21T12:03:00Z 2026-06-21T16:25:00Z 2026-06-21T20:22:00Z 2026-06-21T22:27:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 12, 21), CalculationMethod.MuslimWorldLeague.parameters,
                "2026-12-21T05:59:00Z 2026-12-21T08:04:00Z 2026-12-21T12:00:00Z 2026-12-21T13:38:00Z 2026-12-21T15:53:00Z 2026-12-21T17:51:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 6, 21), CalculationMethod.MoonsightingCommittee.parameters,
                "2026-06-21T01:43:00Z 2026-06-21T03:43:00Z 2026-06-21T12:07:00Z 2026-06-21T16:25:00Z 2026-06-21T20:25:00Z 2026-06-21T21:42:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 6, 21), CalculationMethod.MoonsightingCommittee.parameters.copy(shafaq = Shafaq.AHMER),
                "2026-06-21T01:43:00Z 2026-06-21T03:43:00Z 2026-06-21T12:07:00Z 2026-06-21T16:25:00Z 2026-06-21T20:25:00Z 2026-06-21T21:42:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 6, 21), CalculationMethod.MoonsightingCommittee.parameters.copy(shafaq = Shafaq.ABYAD),
                "2026-06-21T01:43:00Z 2026-06-21T03:43:00Z 2026-06-21T12:07:00Z 2026-06-21T16:25:00Z 2026-06-21T20:25:00Z 2026-06-21T22:52:00Z"),
            golden("London", 51.5074, -0.1278, CalendarDay(2026, 12, 21), CalculationMethod.MoonsightingCommittee.parameters,
                "2026-12-21T06:22:00Z 2026-12-21T08:04:00Z 2026-12-21T12:04:00Z 2026-12-21T13:38:00Z 2026-12-21T15:56:00Z 2026-12-21T17:32:00Z"),
            golden("Sydney", -33.8688, 151.2093, CalendarDay(2026, 6, 21), CalculationMethod.MoonsightingCommittee.parameters,
                "2026-06-20T19:31:00Z 2026-06-20T21:00:00Z 2026-06-21T02:02:00Z 2026-06-21T04:36:00Z 2026-06-21T06:57:00Z 2026-06-21T08:23:00Z"),
            golden("Oslo", 59.9139, 10.7522, CalendarDay(2026, 6, 21), CalculationMethod.MoonsightingCommittee.parameters,
                "2026-06-21T01:09:00Z 2026-06-21T01:54:00Z 2026-06-21T11:24:00Z 2026-06-21T16:00:00Z 2026-06-21T20:47:00Z 2026-06-21T21:28:00Z"),
            golden("Oslo", 59.9139, 10.7522, CalendarDay(2026, 6, 21), CalculationMethod.MuslimWorldLeague.parameters,
                "2026-06-21T01:09:00Z 2026-06-21T01:54:00Z 2026-06-21T11:20:00Z 2026-06-21T16:00:00Z 2026-06-21T20:44:00Z 2026-06-21T21:28:00Z"),
            golden("Oslo", 59.9139, 10.7522, CalendarDay(2026, 12, 21), CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.SEVENTH_OF_THE_NIGHT),
                "2026-12-21T05:43:00Z 2026-12-21T08:18:00Z 2026-12-21T11:16:00Z 2026-12-21T12:07:00Z 2026-12-21T14:12:00Z 2026-12-21T16:47:00Z"),
            golden("Anadyr", 64.7337, 177.5155, CalendarDay(2026, 3, 21), CalculationMethod.MuslimWorldLeague.parameters,
                "2026-03-20T16:29:00Z 2026-03-20T18:09:00Z 2026-03-21T00:18:00Z 2026-03-21T03:16:00Z 2026-03-21T06:27:00Z 2026-03-21T08:07:00Z"),
            golden("Taveuni", -16.85, -179.95, CalendarDay(2026, 3, 21), CalculationMethod.MuslimWorldLeague.parameters,
                "2026-03-21T16:52:00Z 2026-03-21T18:04:00Z 2026-03-22T00:08:00Z 2026-03-22T03:28:00Z 2026-03-22T06:09:00Z 2026-03-22T07:17:00Z"),
            golden("Kiritimati", 1.8721, -157.4278, CalendarDay(2028, 2, 29), CalculationMethod.MuslimWorldLeague.parameters,
                "2028-02-29T15:30:00Z 2028-02-29T16:40:00Z 2028-02-29T22:43:00Z 2028-03-01T01:57:00Z 2028-03-01T04:44:00Z 2028-03-01T05:50:00Z"),
        )
        for ((_, check) in cases) check()
    }
}

/** A moment of the tests as `2026-03-21T02:08:00Z`, the way Adhan's instants read. */
internal fun utcIso(utcSeconds: Long): String {
    val day = CalendarDay.fromEpochDay(utcSeconds.floorDiv(CalendarDay.SECONDS_PER_DAY))
    val second = utcSeconds.mod(CalendarDay.SECONDS_PER_DAY)
    fun two(n: Long) = n.toString().padStart(2, '0')
    return "$day" + "T" + two(second / 3600) + ":" + two(second / 60 % 60) + ":" + two(second % 60) + "Z"
}
