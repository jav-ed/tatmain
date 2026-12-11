package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.CalculationParameters
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.model.Rounding
import com.example.quran.core.time.CalendarDay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrayerTimesTest {
    private val makkah = Coordinates(21.4225, 39.8262)
    private val day = CalendarDay(2026, 3, 21)

    @Test
    fun theTimesComeInTheOrderOfTheDayAndNoonSitsInTheMiddleOfTheDay() {
        val t = PrayerTimes(makkah, day, CalculationMethod.MuslimWorldLeague.parameters)
        assertTrue(t.fajr < t.sunrise && t.sunrise < t.dhuhr && t.dhuhr < t.asr && t.asr < t.maghrib && t.maghrib < t.isha, "the six times are not in order")
        // Sunrise to Dhuhr and Dhuhr to sunset are the two halves of the day, within the minutes the method adds to Dhuhr.
        assertTrue(abs((t.dhuhr - t.sunrise) - (t.maghrib - t.dhuhr)) < 4 * 60)
    }

    @Test
    fun aPersonalAdjustmentMovesOnlyThatPrayerByExactlyThoseMinutes() {
        val base = CalculationMethod.Karachi.parameters
        val plain = PrayerTimes(makkah, day, base)
        val moved = PrayerTimes(makkah, day, base.copy(prayerAdjustments = PrayerAdjustments(fajr = 2, isha = -3)))
        assertEquals(plain.fajr + 2 * 60, moved.fajr)
        assertEquals(plain.isha - 3 * 60, moved.isha)
        assertEquals(plain.dhuhr, moved.dhuhr)
    }

    @Test
    fun theCurrentAndTheNextPrayerChangeOnTheSecondOfEachTime() {
        val t = PrayerTimes(makkah, day, CalculationMethod.UmmAlQura.parameters)
        assertEquals(Prayer.NONE, t.currentPrayer(t.fajr - 1))
        assertEquals(Prayer.FAJR, t.nextPrayer(t.fajr - 1))
        assertEquals(Prayer.FAJR, t.currentPrayer(t.fajr))
        assertEquals(Prayer.SUNRISE, t.nextPrayer(t.fajr))
        assertEquals(Prayer.ASR, t.currentPrayer(t.asr))
        assertEquals(Prayer.MAGHRIB, t.nextPrayer(t.asr))
        assertEquals(Prayer.ISHA, t.currentPrayer(t.isha + 3600))
        assertEquals(Prayer.NONE, t.nextPrayer(t.isha))
        assertEquals(t.maghrib, t.timeForPrayer(Prayer.MAGHRIB))
        assertNull(t.timeForPrayer(Prayer.NONE))
    }

    @Test
    fun aDayWithoutASunriseStopsWithAMessageThatNamesTheDayThePlaceAndTheMethod() {
        // Tromso in midsummer: the sun does not set. Adhan throws an empty IllegalStateException here.
        val error = assertFailsWith<PrayerTimesUnavailable> { PrayerTimes(Coordinates(69.6492, 18.9553), CalendarDay(2026, 6, 21), CalculationMethod.MuslimWorldLeague.parameters) }
        val message = error.message!!
        for (part in listOf("2026-06-21", "69.6492", "18.9553", "Muslim World League", "polar")) assertTrue(part in message, "the message does not say '$part': $message")
        // Longyearbyen at midwinter: the sun does not rise.
        assertFailsWith<PrayerTimesUnavailable> { PrayerTimes(Coordinates(78.2232, 15.6267), CalendarDay(2026, 12, 21), CalculationMethod.MuslimWorldLeague.parameters) }
    }

    @Test
    fun twoTimesTooCloseTogetherAreRefusedWithTheNamesOfBoth() {
        // Isha one minute after Maghrib is not a prayer time any rule would give, so Adhan's guard of five minutes refuses it.
        val error = assertFailsWith<PrayerTimesUnavailable> { PrayerTimes(makkah, day, CalculationParameters(fajrAngle = 18.0, ishaInterval = 1)) }
        assertTrue("Isha is only 1 min after Maghrib" in error.message!!, error.message)
    }

    @Test
    fun theQiblaIsTheGreatCircleBearingToTheKaabaAndPointsEastFromLondon() {
        val kaaba = Coordinates(21.4225241, 39.8261818)
        for (place in listOf(Coordinates(51.5074, -0.1278), Coordinates(40.7128, -74.0060), Coordinates(-33.8688, 151.2093), Coordinates(35.6762, 139.6503))) {
            // The textbook formula for the first bearing between two points, written the other way round than Adhan's.
            val rad = PI / 180
            val dLon = (kaaba.longitude - place.longitude) * rad
            val y = sin(dLon) * cos(kaaba.latitude * rad)
            val x = cos(place.latitude * rad) * sin(kaaba.latitude * rad) - sin(place.latitude * rad) * cos(kaaba.latitude * rad) * cos(dLon)
            val bearing = (atan2(y, x) / rad + 360) % 360
            assertEquals(bearing, Qibla(place).direction, 1e-6, "Qibla of $place")
        }
        assertTrue(Qibla(Coordinates(51.5074, -0.1278)).direction in 110.0..125.0, "London looks south east to the Kaaba")
    }

    @Test
    fun theNightIsSplitInHalfAndInThirdsFromMaghribToTheNextFajr() {
        val t = PrayerTimes(makkah, day, CalculationMethod.UmmAlQura.parameters)
        val night = PrayerTimes(makkah, day.plusDays(1), CalculationMethod.UmmAlQura.parameters).fajr - t.maghrib
        val sunnah = SunnahTimes(t)
        // Rounded to the nearest minute, so within half a minute of the exact point.
        assertTrue(abs(sunnah.middleOfTheNight - (t.maghrib + night / 2.0)) <= 30)
        assertTrue(abs(sunnah.lastThirdOfTheNight - (t.maghrib + night * 2.0 / 3.0)) <= 30)
    }

    @Test
    fun everyMethodOfTheTableKnowsItselfAndHasAName() {
        assertEquals(CalculationMethod.entries.size, CalculationMethod.entries.map { it.displayName }.toSet().size, "two methods share a name")
        for (method in CalculationMethod.entries) assertEquals(method, method.parameters.method)
        assertEquals(Rounding.UP, CalculationMethod.Singapore.parameters.rounding)
        assertEquals(0.0, CalculationMethod.Other.parameters.fajrAngle)
    }

    @Test
    fun aPlaceOutsideTheGlobeIsRefusedWithTheNumber() {
        assertTrue("91" in assertFailsWith<IllegalArgumentException> { Coordinates(91.0, 0.0) }.message!!)
        assertTrue("181" in assertFailsWith<IllegalArgumentException> { Coordinates(0.0, 181.0) }.message!!)
    }
}
