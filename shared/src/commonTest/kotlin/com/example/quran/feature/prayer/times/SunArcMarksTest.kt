package com.example.quran.feature.prayer.times

import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Where the dots and the sun stand on the arc of the day: by the true share of the time between Fajr and Isha, and not at all where the day is not on the arc. */
class SunArcMarksTest {
    private val makkah = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh")
    private val settings = PrayerSettings(place = makkah, method = CalculationMethod.MuslimWorldLeague)
    private val day = CalendarDay(2026, 10, 9)

    private fun outlookAt(now: Long): PrayerOutlook.Ready = assertIs<PrayerOutlook.Ready>(prayerOutlook(settings, FakeZonedClock(now), now))

    // A moment of the day in UTC, found from the times of the page itself.
    private val noon = day.startUtcSeconds + 9 * 3600L

    @Test
    fun theFiveDotsRunFromFajrAtTheStartToIshaAtTheEndWithoutTheSunrise() {
        val marks = SunArcMarks.of(outlookAt(noon))
        assertEquals(listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), marks.prayers.map { it.prayer })
        assertEquals(0f, marks.prayers.first().share)
        assertEquals(1f, marks.prayers.last().share)
        assertTrue(marks.prayers.zipWithNext().all { (a, b) -> a.share < b.share })
    }

    @Test
    fun theSunStandsWhereTheTimeIsBetweenFajrAndIsha() {
        val outlook = outlookAt(noon)
        val fajr = outlook.timeOf(Prayer.FAJR).utcSeconds
        val isha = outlook.timeOf(Prayer.ISHA).utcSeconds
        val halfway = (fajr + isha) / 2
        assertEquals(0.5f, SunArcMarks.of(outlookAt(halfway)).now!!, 0.001f)
        assertFalse(SunArcMarks.of(outlookAt(halfway)).passed)
    }

    @Test
    fun beforeFajrAndAfterIshaTheDayIsNotOnTheArc() {
        val outlook = outlookAt(noon)
        val before = SunArcMarks.of(outlookAt(outlook.timeOf(Prayer.FAJR).utcSeconds - 60))
        assertNull(before.now)
        assertFalse(before.passed)
        val after = SunArcMarks.of(outlookAt(outlook.timeOf(Prayer.ISHA).utcSeconds + 60))
        assertNull(after.now)
        assertTrue(after.passed)
    }

    @Test
    fun theNextPrayerOfTodayIsMarkedAndTomorrowsFajrIsNot() {
        val outlook = outlookAt(noon)
        val maghrib = outlook.timeOf(Prayer.MAGHRIB).utcSeconds
        assertEquals(Prayer.MAGHRIB, SunArcMarks.of(outlookAt(maghrib - 60)).next)
        // The sunrise is a time and not a prayer, so after Fajr the next prayer is Dhuhr.
        assertEquals(Prayer.DHUHR, SunArcMarks.of(outlookAt(outlook.timeOf(Prayer.FAJR).utcSeconds + 60)).next)
        // After Isha the next is the Fajr of tomorrow, not today's dot at the start of the arc.
        assertNull(SunArcMarks.of(outlookAt(outlook.timeOf(Prayer.ISHA).utcSeconds + 60)).next)
    }
}
