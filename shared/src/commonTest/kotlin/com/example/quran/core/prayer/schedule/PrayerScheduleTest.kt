package com.example.quran.core.prayer.schedule

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.times.PrayerTimes
import com.example.quran.core.prayer.times.Qibla
import com.example.quran.core.prayer.times.unavailable
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the page is told for the reader's choices at a moment: the missing choices, the six times, the next prayer, the night, the notes and the days without times. */
class PrayerScheduleTest {
    private val makkah = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh")
    private val london = PrayerPlace("London", "Britain (UK)", Coordinates(51.5083, -0.1253), "Europe/London")
    private val tromso = PrayerPlace("Tromso", "Norway", Coordinates(69.6492, 18.9553), "Arctic/Longyearbyen")
    private val mwl = PrayerSettings(place = makkah, method = CalculationMethod.MuslimWorldLeague)

    private fun utc(day: CalendarDay, hour: Int, minute: Int = 0): Long = day.startUtcSeconds + hour * 3600L + minute * 60L

    private fun ready(settings: PrayerSettings, now: Long): PrayerOutlook.Ready {
        val outlook = prayerOutlook(settings, FakeZonedClock(now), now)
        return assertIs<PrayerOutlook.Ready>(outlook, "outlook was $outlook")
    }

    @Test
    fun whatIsMissingIsNamedAndNothingIsGuessed() {
        val clock = FakeZonedClock(0)
        assertEquals(PrayerOutlook.NotSet(needsPlace = true, needsMethod = true), prayerOutlook(PrayerSettings(), clock))
        assertEquals(PrayerOutlook.NotSet(needsPlace = false, needsMethod = true), prayerOutlook(PrayerSettings(place = makkah), clock))
        assertEquals(PrayerOutlook.NotSet(needsPlace = true, needsMethod = false), prayerOutlook(PrayerSettings(method = CalculationMethod.Karachi), clock))
    }

    @Test
    fun theSixTimesAreTheOnesOfTheCalculationInTheOrderOfTheClockOnTheWallOfThePlace() {
        val day = CalendarDay(2026, 3, 21)
        val outlook = ready(mwl, utc(day, 9))
        assertEquals(day, outlook.day)
        val direct = PrayerTimes(makkah.coordinates, day, CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE))
        assertEquals(listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), outlook.times.map { it.prayer })
        assertEquals(listOf(direct.fajr, direct.sunrise, direct.dhuhr, direct.asr, direct.maghrib, direct.isha), outlook.times.map { it.utcSeconds })
        // Makkah is three hours ahead of UTC all year.
        outlook.times.forEach { assertEquals(((it.utcSeconds + 3 * 3600).mod(86_400L)).toInt(), it.secondOfDay) }
        assertTrue(outlook.times.zipWithNext().all { (a, b) -> a.utcSeconds < b.utcSeconds })
    }

    @Test
    fun theDayIsTheDateOnTheWallOfThePlaceNotInUtc() {
        // 22:00 UTC on 8 October is 01:00 on 9 October in Makkah, a Friday.
        val outlook = ready(mwl, utc(CalendarDay(2026, 10, 8), 22))
        assertEquals(CalendarDay(2026, 10, 9), outlook.day)
        assertTrue(outlook.friday)
        assertFalse(ready(mwl, utc(CalendarDay(2026, 10, 8), 12)).friday)
    }

    @Test
    fun beforeFajrTheNextPrayerIsFajrOfTheSameDayAndNoneHasBegun() {
        val day = CalendarDay(2026, 3, 21)
        val fajr = ready(mwl, utc(day, 9)).timeOf(Prayer.FAJR)
        val outlook = ready(mwl, fajr.utcSeconds - 600)
        assertEquals(Prayer.NONE, outlook.current)
        assertEquals(Prayer.FAJR, outlook.next!!.prayer)
        assertFalse(outlook.next!!.tomorrow)
        assertEquals(600, outlook.next!!.secondsLeft)
    }

    @Test
    fun sunriseIsATimeButNeverTheNextPrayer() {
        val day = CalendarDay(2026, 3, 21)
        val times = ready(mwl, utc(day, 9)).times.associate { it.prayer to it.utcSeconds }
        val afterFajr = ready(mwl, times.getValue(Prayer.FAJR) + 60)
        assertEquals(Prayer.FAJR, afterFajr.current)
        assertEquals(Prayer.DHUHR, afterFajr.next!!.prayer)
        val afterSunrise = ready(mwl, times.getValue(Prayer.SUNRISE) + 60)
        assertEquals(Prayer.SUNRISE, afterSunrise.current)
        assertEquals(Prayer.DHUHR, afterSunrise.next!!.prayer)
    }

    @Test
    fun atTheMomentOfAPrayerItIsNoLongerTheNextOne() {
        val day = CalendarDay(2026, 3, 21)
        val dhuhr = ready(mwl, utc(day, 9)).timeOf(Prayer.DHUHR).utcSeconds
        assertEquals(Prayer.DHUHR, ready(mwl, dhuhr - 1).next!!.prayer)
        val at = ready(mwl, dhuhr)
        assertEquals(Prayer.DHUHR, at.current)
        assertEquals(Prayer.ASR, at.next!!.prayer)
    }

    @Test
    fun afterIshaTheNextPrayerIsFajrOfTomorrowWithTheTimeLeftToIt() {
        val day = CalendarDay(2026, 3, 21)
        val isha = ready(mwl, utc(day, 9)).timeOf(Prayer.ISHA).utcSeconds
        val outlook = ready(mwl, isha + 30 * 60)
        assertEquals(Prayer.ISHA, outlook.current)
        val next = outlook.next!!
        assertEquals(Prayer.FAJR, next.prayer)
        assertTrue(next.tomorrow)
        val tomorrowFajr = PrayerTimes(makkah.coordinates, day.plusDays(1), CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE)).fajr
        assertEquals(tomorrowFajr, next.utcSeconds)
        assertEquals(tomorrowFajr - (isha + 30 * 60), next.secondsLeft)
    }

    @Test
    fun theAsrChoiceAndTheMinutesTheReaderAddsReachTheTimes() {
        val now = utc(CalendarDay(2026, 3, 21), 9)
        val plain = ready(mwl, now)
        val hanafi = ready(mwl.copy(madhab = Madhab.HANAFI), now)
        assertTrue(hanafi.timeOf(Prayer.ASR).utcSeconds > plain.timeOf(Prayer.ASR).utcSeconds)
        val added = ready(mwl.copy(adjustments = PrayerAdjustments(dhuhr = 2, isha = -3)), now)
        assertEquals(plain.timeOf(Prayer.DHUHR).utcSeconds + 120, added.timeOf(Prayer.DHUHR).utcSeconds)
        assertEquals(plain.timeOf(Prayer.ISHA).utcSeconds - 180, added.timeOf(Prayer.ISHA).utcSeconds)
    }

    @Test
    fun theMakkahMethodAddsThirtyMinutesToIshaInRamadanByTheUmmAlQuraCalendar() {
        val settings = PrayerSettings(place = makkah, method = CalculationMethod.UmmAlQura)
        fun gap(day: CalendarDay): Long {
            val outlook = ready(settings, utc(day, 9))
            return outlook.timeOf(Prayer.ISHA).utcSeconds - outlook.timeOf(Prayer.MAGHRIB).utcSeconds
        }
        val firstOfRamadan = HijriConverter.toGregorian(HijriDate(1447, 9, 1), HijriCount.UmmAlQura)
        val firstOfShawwal = HijriConverter.toGregorian(HijriDate(1447, 10, 1), HijriCount.UmmAlQura)
        assertEquals(90 * 60L, gap(firstOfRamadan.plusDays(-1)))
        assertEquals(120 * 60L, gap(firstOfRamadan))
        assertEquals(120 * 60L, gap(firstOfShawwal.plusDays(-1)))
        assertEquals(90 * 60L, gap(firstOfShawwal))
        assertEquals(listOf(RuleNote.RamadanIsha(120)), ready(settings, utc(firstOfRamadan, 9)).notes)
        assertEquals(emptyList(), ready(settings, utc(firstOfRamadan.plusDays(-1), 9)).notes)
    }

    @Test
    fun otherMethodsKeepTheirIshaInRamadan() {
        val firstOfRamadan = HijriConverter.toGregorian(HijriDate(1447, 9, 1), HijriCount.UmmAlQura)
        val before = ready(mwl, utc(firstOfRamadan.plusDays(-1), 9))
        val during = ready(mwl, utc(firstOfRamadan, 9))
        assertTrue(during.notes.isEmpty() && before.notes.isEmpty())
    }

    @Test
    fun theMakkahMethodOutsideTheCalendarTableIsADayWithoutTimesThatSaysWhy() {
        val outlook = prayerOutlook(PrayerSettings(place = makkah, method = CalculationMethod.UmmAlQura), FakeZonedClock(0), utc(CalendarDay(2500, 1, 1), 9))
        val unavailable = assertIs<PrayerOutlook.Unavailable>(outlook)
        assertTrue("Umm al-Qura" in unavailable.reason && "Ramadan" in unavailable.reason, unavailable.reason)
    }

    @Test
    fun theHijriDateIsTheOneOfTheWallDateAndIsAbsentWhereTheTableDoesNotReach() {
        val outlook = ready(mwl, utc(CalendarDay(2026, 10, 9), 9))
        assertEquals(HijriConverter.toHijri(CalendarDay(2026, 10, 9), HijriCount.UmmAlQura), outlook.hijri)
        assertNull(ready(mwl, utc(CalendarDay(2500, 1, 1), 9)).hijri)
    }

    @Test
    fun theHijriDateFollowsTheCountAndTheAdjustmentTheReaderChose() {
        val now = utc(CalendarDay(2026, 10, 9), 9)
        val day = CalendarDay(2026, 10, 9)
        fun hijri(calendar: CalendarSettings) = assertIs<PrayerOutlook.Ready>(prayerOutlook(mwl, FakeZonedClock(now), now, calendar)).hijri
        assertEquals(HijriConverter.toHijri(day, HijriCount.TabularCivil, -1), hijri(CalendarSettings(HijriCount.TabularCivil, -1)))
        assertEquals(HijriConverter.toHijri(day, HijriCount.UmmAlQura, 2), hijri(CalendarSettings(adjustmentDays = 2)))
        assertEquals(hijri(CalendarSettings()), ready(mwl, now).hijri, "no choice is the way the page always counted")
    }

    @Test
    fun theRamadanIshaOfMakkahStaysOnUmmAlQuraWhateverTheReaderCounts() {
        // 1 Ramadan 1447 is Wednesday 18 February 2026 by Umm al-Qura: the method names its own authority, so a reader who counts another way does not move the 120 minutes.
        val now = utc(CalendarDay(2026, 2, 18), 9)
        val settings = PrayerSettings(place = makkah, method = CalculationMethod.UmmAlQura)
        val asUmmAlQura = assertIs<PrayerOutlook.Ready>(prayerOutlook(settings, FakeZonedClock(now), now, CalendarSettings()))
        val otherCount = assertIs<PrayerOutlook.Ready>(prayerOutlook(settings, FakeZonedClock(now), now, CalendarSettings(HijriCount.TabularCivil, -2)))
        assertEquals(asUmmAlQura.timeOf(Prayer.ISHA), otherCount.timeOf(Prayer.ISHA))
        assertTrue(otherCount.notes.any { it is RuleNote.RamadanIsha })
    }

    @Test
    fun theNightRunsFromMaghribToSunriseAndForTheJafariMethodsToFajr() {
        val now = utc(CalendarDay(2026, 3, 21), 9)
        val sunrise = ready(mwl, now).night!!
        assertFalse(sunrise.endsAtFajr)
        val today = PrayerTimes(makkah.coordinates, CalendarDay(2026, 3, 21), CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE))
        val tomorrow = today.copy(day = CalendarDay(2026, 3, 22))
        // Half way, cut to the nearest minute: the doubled distance is the night to within a minute (30 seconds each way).
        val night = tomorrow.sunrise - today.maghrib
        assertTrue(abs(night - 2 * (sunrise.middle.utcSeconds - today.maghrib)) <= 60, "the middle is not half way: night $night, middle at ${sunrise.middle.utcSeconds - today.maghrib}")
        assertTrue(sunrise.lastThird.utcSeconds > sunrise.middle.utcSeconds)
        val jafari = ready(mwl.copy(method = CalculationMethod.Jafari), now).night!!
        assertTrue(jafari.endsAtFajr)
        assertTrue(jafari.middle.utcSeconds < sunrise.middle.utcSeconds, "ending at Fajr, the night is shorter and its middle earlier")
    }

    @Test
    fun theRuleForFarNorthPlacesIsNamedWhereItSetFajrAndIsha() {
        val outlook = ready(PrayerSettings(place = london, method = CalculationMethod.MuslimWorldLeague), utc(CalendarDay(2026, 6, 21), 12))
        val note = outlook.notes.filterIsInstance<RuleNote.LimitedByRule>().single()
        assertEquals(listOf(Prayer.FAJR, Prayer.ISHA), note.prayers)
        assertEquals(HighLatitudeRule.TWILIGHT_ANGLE, note.rule)
        // The same city in March needs no rule, and says nothing.
        assertTrue(ready(PrayerSettings(place = london, method = CalculationMethod.MuslimWorldLeague), utc(CalendarDay(2026, 3, 21), 12)).notes.isEmpty())
    }

    @Test
    fun whereTheSunDoesNotRiseOrSetThePageSaysSoAndShowsNoTimes() {
        val settings = PrayerSettings(place = tromso, method = CalculationMethod.MuslimWorldLeague)
        val outlook = assertIs<PrayerOutlook.Unavailable>(prayerOutlook(settings, FakeZonedClock(0), utc(CalendarDay(2026, 6, 21), 12)))
        assertTrue(outlook.sunDoesNotRiseOrSet)
        assertEquals(CalendarDay(2026, 6, 21), outlook.day)
        assertTrue("does not rise or set" in outlook.reason, outlook.reason)
    }

    @Test
    fun theReaderCanChooseTheTimesOfThe48thParallelAndTheyAreNamedAsThat() {
        val settings = PrayerSettings(place = tromso, method = CalculationMethod.MuslimWorldLeague, polar = PolarChoice.Parallel48)
        val day = CalendarDay(2026, 6, 21)
        val outlook = ready(settings, utc(day, 12))
        assertEquals(listOf<RuleNote>(RuleNote.ParallelUsed(48.0)), outlook.notes.filterIsInstance<RuleNote.ParallelUsed>())
        val direct = PrayerTimes(Coordinates(48.0, 18.9553), day, CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE))
        assertEquals(direct.fajr, outlook.timeOf(Prayer.FAJR).utcSeconds)
        assertEquals(direct.isha, outlook.timeOf(Prayer.ISHA).utcSeconds)
    }

    @Test
    fun theParallelIsOnlyForTheSunThatDoesNotRiseNotForOtherFailuresOrOtherPlaces() {
        // A place at 30 degrees never has a polar day, so nothing about it is replaced even when the reader chose the parallel.
        val settings = PrayerSettings(place = makkah, method = CalculationMethod.MuslimWorldLeague, polar = PolarChoice.Parallel48)
        assertTrue(ready(settings, utc(CalendarDay(2026, 6, 21), 12)).notes.none { it is RuleNote.ParallelUsed })
    }

    @Test
    fun theSouthernPolarDaysUseTheSouthern48thParallel() {
        val settings = PrayerSettings(
            place = PrayerPlace("Station", null, Coordinates(-78.0, 16.0), "UTC"),
            method = CalculationMethod.MuslimWorldLeague,
            polar = PolarChoice.Parallel48,
        )
        val day = CalendarDay(2026, 12, 21)
        val outlook = ready(settings, utc(day, 12))
        val direct = PrayerTimes(Coordinates(-48.0, 16.0), day, CalculationMethod.MuslimWorldLeague.parameters.copy(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE))
        assertEquals(direct.dhuhr, outlook.timeOf(Prayer.DHUHR).utcSeconds)
    }

    @Test
    fun theQiblaIsTheBearingOfThePlace() {
        assertEquals(Qibla(london.coordinates).direction, ready(PrayerSettings(place = london, method = CalculationMethod.MuslimWorldLeague), utc(CalendarDay(2026, 3, 21), 12)).qiblaDegrees)
    }
}
