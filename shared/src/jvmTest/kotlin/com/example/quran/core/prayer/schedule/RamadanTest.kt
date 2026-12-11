package com.example.quran.core.prayer.schedule

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.time.FakeZonedClock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Ramadan helper without a screen. Ramadan 1447 began on 18 February 2026 by Umm al-Qura, so 1 March 2026 is its 12th day (the same dates the month table test relies on). The
 * times are the ones of the page, so the helper must agree with them to the second, and outside Ramadan there is nothing to say.
 */
class RamadanTest {
    private val clock = FakeZonedClock(0)
    private val makkah = PrayerSettings(place = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh"), method = CalculationMethod.UmmAlQura)
    private val calendar = CalendarSettings()

    private fun outlookAt(moment: String, settings: PrayerSettings = makkah) =
        assertIs<PrayerOutlook.Ready>(prayerOutlook(settings, clock, Instant.parse(moment).epochSecond, calendar))

    private fun ramadanAt(moment: String, imsak: Int = 0): RamadanDay? {
        val outlook = outlookAt(moment)
        return ramadanOf(outlook, imsak, HijriConverter.monthLength(1447, 9, HijriCount.UmmAlQura))
    }

    @Test
    fun onADayOfRamadanTheDayIsCountedAndTheFastIsBetweenFajrAndMaghrib() {
        val day = assertNotNull(ramadanAt("2026-03-01T10:00:00Z"))
        val outlook = outlookAt("2026-03-01T10:00:00Z")
        assertEquals(1447, day.hijriYear)
        assertEquals(12, day.dayNumber)
        assertEquals(outlook.timeOf(Prayer.FAJR).utcSeconds, day.fajr.utcSeconds)
        assertEquals(outlook.timeOf(Prayer.MAGHRIB).utcSeconds, day.iftar.utcSeconds)
        assertNull(day.imsak)
        assertEquals(day.fajr, day.fastBegins)
        assertEquals(FastPhase.Fasting, day.phase)
        assertEquals(day.iftar.utcSeconds - Instant.parse("2026-03-01T10:00:00Z").epochSecond, day.secondsLeft)
        assertTrue(day.progress > 0f && day.progress < 1f, "the fast is under way: ${day.progress}")
    }

    @Test
    fun imsakIsTheMinutesTheReaderChoseBeforeFajrAndTheFastBeginsThere() {
        val day = assertNotNull(ramadanAt("2026-03-01T01:30:00Z", imsak = 10))
        val imsak = assertNotNull(day.imsak)
        assertEquals(day.fajr.utcSeconds - 600, imsak.utcSeconds)
        assertEquals(day.fajr.secondOfDay - 600, imsak.secondOfDay)
        assertEquals(imsak, day.fastBegins)
        assertEquals(FastPhase.BeforeFast, day.phase)
        assertEquals(imsak.utcSeconds - Instant.parse("2026-03-01T01:30:00Z").epochSecond, day.secondsLeft)
        assertEquals(0f, day.progress)
    }

    @Test
    fun afterMaghribTheFastOfTheDayIsOverAndNothingIsLeftToCount() {
        val day = assertNotNull(ramadanAt("2026-03-01T17:00:00Z"))
        assertEquals(FastPhase.Broken, day.phase)
        assertNull(day.secondsLeft)
        assertEquals(1f, day.progress)
    }

    @Test
    fun theMomentOfImsakIsTheFastWhenTheReaderIsBetweenImsakAndFajr() {
        // Fajr is 05:25 in Makkah (02:25 UTC), so 02:20 UTC is after a 10 minute Imsak and before Fajr.
        val withImsak = assertNotNull(ramadanAt("2026-03-01T02:20:00Z", imsak = 10))
        val without = assertNotNull(ramadanAt("2026-03-01T02:20:00Z", imsak = 0))
        assertEquals(FastPhase.Fasting, withImsak.phase)
        assertEquals(FastPhase.BeforeFast, without.phase)
    }

    @Test
    fun outsideRamadanThereIsNoHelper() {
        val outlook = outlookAt("2026-10-12T10:00:00Z")
        assertNull(ramadanOf(outlook, 10, 30))
    }

    @Test
    fun theHelperFollowsTheReadersOwnCount() {
        // With the adjustment of two days the Hijri date moves, so a day that is Ramadan by the plain count may not be by the adjusted one: the first day of Ramadan is the proof.
        val first = Instant.parse("2026-02-18T10:00:00Z").epochSecond
        val plain = assertIs<PrayerOutlook.Ready>(prayerOutlook(makkah, clock, first, CalendarSettings()))
        val earlier = assertIs<PrayerOutlook.Ready>(prayerOutlook(makkah, clock, first, CalendarSettings(adjustmentDays = -1)))
        assertEquals(1, ramadanOf(plain, 0, 30)?.dayNumber)
        assertNull(ramadanOf(earlier, 0, 30), "with the Hijri date a day behind the 18th of February is still Sha'ban")
    }
}
