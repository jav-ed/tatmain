package com.example.quran.entries.home

import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.feature.home.HomeWords
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pill at the bottom of the home follows the prayer times and says so when there are none. The place and the day are those of `SkyNowTest`. */
class PrayerLineTest {
    private val makkah = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh")
    private val settings = PrayerSettings(place = makkah, method = CalculationMethod.UmmAlQura)
    private val clock = FakeZonedClock(0)
    private val day = CalendarDay(2026, 10, 21)

    // A moment of the wall clock of Makkah on [day], as the seconds since 1970 in UTC.
    private fun at(hour: Int, minute: Int = 0): Long = day.startUtcSeconds - 3 * 3600L + hour * 3600L + minute * 60L

    private fun outlook(hour: Int, minute: Int = 0) = prayerOutlook(settings, clock, at(hour, minute))

    @Test
    fun withoutAPlaceThePillAsksForOneAndHasNoSecondTier() {
        val outlook = prayerOutlook(PrayerSettings(), clock, at(12))
        assertTrue(outlook is PrayerOutlook.NotSet)
        val line = prayerLineOf(outlook, use24Hours = true)
        assertEquals(HomeWords.PRAYER_TIMES_UNSET, line.main)
        assertNull(line.rest)
    }

    @Test
    fun theFirstTierNamesTheNextPrayerWithItsTimeAndTheSecondTheTimeLeft() {
        val line = prayerLineOf(outlook(16), use24Hours = true)
        assertTrue(line.main.startsWith("Maghrib "), line.main)
        assertTrue(checkNotNull(line.rest) { "a prayer that comes has a time left" }.startsWith("in "), line.rest)
    }

    @Test
    fun theClockOfThePillIsTheReadersOwn() {
        assertTrue("PM" in prayerLineOf(outlook(16), use24Hours = false).main)
        assertTrue("PM" !in prayerLineOf(outlook(16), use24Hours = true).main)
    }
}
