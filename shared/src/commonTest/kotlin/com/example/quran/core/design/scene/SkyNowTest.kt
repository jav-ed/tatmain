package com.example.quran.core.design.scene

import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.core.design.scene.time.SkyMoment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The sky of the home comes from the prayer times of the place and is the calm one when there are none. The place is Makkah, three hours ahead of UTC, on the day the pictures of the home
 * are made for; the times are those of the Umm al-Qura method (Fajr 05:02, sunrise 06:19, Dhuhr 12:05, Asr 15:24, Maghrib 17:52, Isha 19:22 on that day, as the prayer page shows them).
 * The light itself is tested with the model of the day ([com.example.quran.core.design.scene.time.SkyMomentTest]); this test guards the way the home hands the times to it.
 */
class SkyNowTest {
    private val makkah = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh")
    private val settings = PrayerSettings(place = makkah, method = CalculationMethod.UmmAlQura)
    private val clock = FakeZonedClock(0)
    private val day = CalendarDay(2026, 10, 21)

    // A moment of the wall clock of Makkah on [day], as the seconds since 1970 in UTC.
    private fun at(hour: Int, minute: Int = 0): Long = day.startUtcSeconds - 3 * 3600L + hour * 3600L + minute * 60L

    private fun outlook(hour: Int, minute: Int = 0) = prayerOutlook(settings, clock, at(hour, minute))

    private fun moon(hour: Int) = MoonPhase.of(at(hour))

    @Test
    fun theSkyIsTheLightOfTheHourAtThePlace() {
        val night = skyNowOf(outlook(2), moon(2)).moment
        assertEquals(1f, night.tone.night, 0.001f, "the dark of the night before Fajr")
        assertFalse(checkNotNull(night.lead(inFront = false)) { "the moon is out before Fajr" }.isSun)

        val noon = skyNowOf(outlook(12, 5), moon(12)).moment
        assertEquals(0f, noon.tone.night, 0.001f, "no night at Dhuhr")
        assertTrue(checkNotNull(noon.lead(inFront = false)) { "the sun stands high at Dhuhr" }.isSun)
    }

    @Test
    fun withoutAPlaceTheSkyIsTheCalmOneThatIsNoHour() {
        val outlook = prayerOutlook(PrayerSettings(), clock, at(12))
        assertTrue(outlook is PrayerOutlook.NotSet)
        val sky = skyNowOf(outlook, moon(12))
        assertSame(SkyMoment.Unset, sky.moment)
        assertNull(sky.day, "without prayer times no hour can be tried")
    }
}
