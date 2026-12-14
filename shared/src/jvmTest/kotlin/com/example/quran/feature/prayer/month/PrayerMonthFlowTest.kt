package com.example.quran.feature.prayer.month

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.quran.FlowTest
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.core.calendar.MonthNames
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The month of prayer times as a reader uses it, on a phone whose clock stands still on Friday 9 October 2026 (28 Rabi' al-Thani 1448): the page of today leads to it, it opens on the
 * Hijri month of today (on today) with the Gregorian months its days fall in, the arrows move one month and "Today" brings the reader back, the swap puts the Gregorian month first, and
 * without a place it asks for one. The numbers are proven in the core test.
 */
@OptIn(ExperimentalTestApi::class)
class PrayerMonthFlowTest : FlowTest() {
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSecond })
    private val makkahPlace = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh")
    private val makkah = PrayerSettings(place = makkahPlace, method = CalculationMethod.UmmAlQura)

    private fun storeWith(settings: PrayerSettings, calendar: CalendarSettings = CalendarSettings()): SettingsStore =
        newStore().also { runBlocking { it.prayer.save(settings); it.calendar.save(calendar) } }

    private fun gregorianFirst(settings: PrayerSettings = makkah) = storeWith(settings, CalendarSettings(lead = DateLead.Gregorian))

    // With the Hijri date first, which is what a reader gets until they choose otherwise.

    @Test
    fun thePageOfTodayLeadsToTheMonthAndItOpensOnTheHijriMonthOfToday() = runApp(storeWith(makkah), ready = "Maghrib", startRoutes = parseStartRoute("prayer"), zonedClock = friday) {
        assertShown("Every day of Rabi' al-Thani with its six times")
        onNodeWithText("The month").performScrollTo().performClick()

        assertShown("Rabi' al-Thani 1448")
        assertShown(MonthNames.arabic(4))
        assertShown("Makkah · September to October 2026")
    }

    @Test
    fun theArrowsMoveOneHijriMonth() = runApp(storeWith(makkah), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
        onNodeWithContentDescription("Next month").performClick()
        assertShown("Jumada al-Ula 1448")
        assertShown("Makkah · October to November 2026")
        assertDescribed("Monday 12 October 2026", substring = true)

        onNodeWithContentDescription("Previous month").performClick()
        onNodeWithContentDescription("Previous month").performClick()
        assertShown("Rabi' al-Awwal 1448")
    }

    @Test
    fun theMonthOfTodayOpensOnTodayAndAnotherMonthOnItsFirstDay() = runApp(storeWith(makkah), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
        // The 28th is among the last rows of the month, so the first days are scrolled out of the list.
        assertDescribed("Friday 9 October 2026", substring = true)
        assertNotDescribed("Saturday 12 September 2026", substring = true)

        onNodeWithContentDescription("Next month").performClick()
        assertShown("Jumada al-Ula 1448")
        assertDescribed("Monday 12 October 2026", substring = true)
    }

    @Test
    fun todayBringsTheReaderBackToTheMonthOfToday() = runApp(storeWith(makkah), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
        assertMissing("Today")

        onNodeWithContentDescription("Previous month").performClick()
        assertShown("Rabi' al-Awwal 1448")
        onNodeWithText("Today").performClick()

        assertShown("Rabi' al-Thani 1448")
        assertMissing("Today")
        assertDescribed("Friday 9 October 2026", substring = true)
    }

    @Test
    fun theSwapPutsTheGregorianMonthFirstAndTheChoiceIsKept() {
        val store = storeWith(makkah)
        runApp(store, ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
            onNodeWithContentDescription("Put the Gregorian month first").performClick()
            assertShown("October 2026")
            assertShown("Rabi' al-Thani to Jumada al-Ula 1448")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.calendar.load() }.lead == DateLead.Gregorian }

            onNodeWithContentDescription("Put the Hijri month first").performClick()
            assertShown("Rabi' al-Thani 1448")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.calendar.load() }.lead == DateLead.Hijri }
        }
    }

    @Test
    fun whereTheCountHasNoHijriMonthThePageSaysSoAndTheSwapShowsTheGregorianOne() {
        val league = makkah.copy(method = CalculationMethod.MuslimWorldLeague)
        val farFuture = JavaZonedClock(now = { Instant.parse("2200-01-01T12:00:00Z").epochSecond })
        runApp(storeWith(league), ready = "No month to show here", startRoutes = parseStartRoute("prayer:month"), zonedClock = farFuture) {
            assertShown("The Umm al-Qura count has dates for the Hijri years 1300 to 1600", substring = true)
            onNodeWithContentDescription("Put the Gregorian month first").performClick()
            assertShown("January 2200")
        }
    }

    @Test
    fun withoutAPlaceTheMonthAsksForOne() = runApp(newStore(), ready = "Choose your place", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
        assertShown("Calculation method")
        assertMissing("Rabi' al-Thani 1448")
    }

    // With the Gregorian date first, as a reader who chose it.

    @Test
    fun withTheGregorianDateFirstTheMonthOpensOnTheGregorianMonthOfTodayWithTheHijriMonthsItFallsIn() = runApp(gregorianFirst(), ready = "Maghrib", startRoutes = parseStartRoute("prayer"), zonedClock = friday) {
        assertShown("Every day of October with its six times")
        onNodeWithText("The month").performScrollTo().performClick()

        assertShown("October 2026")
        assertShown("Rabi' al-Thani to Jumada al-Ula 1448")
        assertShown("Makkah, Saudi Arabia")
        assertShown("1 Jumada al-Ula 1448")
    }

    @Test
    fun withTheGregorianDateFirstTheArrowsMoveOneGregorianMonth() = runApp(gregorianFirst(), ready = "October 2026", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
        onNodeWithContentDescription("Next month").performClick()
        assertShown("November 2026")
        assertDescribed("Sunday 1 November 2026", substring = true)

        onNodeWithContentDescription("Previous month").performClick()
        onNodeWithContentDescription("Previous month").performClick()
        assertShown("September 2026")
    }

    @Test
    fun withTheGregorianDateFirstTheFirstDaysOfTheMonthAreScrolledOutAndTodayBringsTheReaderBack() = runApp(gregorianFirst(), ready = "October 2026", startRoutes = parseStartRoute("prayer:month"), zonedClock = friday) {
        // Friday 9 October is the third row from the top of the list, so the first days of the month are scrolled out of it.
        assertDescribed("Friday 9 October 2026", substring = true)
        assertNotDescribed("Thursday 1 October 2026", substring = true)

        onNodeWithContentDescription("Previous month").performClick()
        assertShown("September 2026")
        onNodeWithText("Today").performClick()
        assertShown("October 2026")
        assertDescribed("Friday 9 October 2026", substring = true)
    }

    @Test
    fun whereTheSunDoesNotSetTheMonthOffersTheParallelAndSavesTheChoice() {
        val tromso = PrayerSettings(place = PrayerPlace("Tromso", null, Coordinates(69.6492, 18.9553), "Europe/Oslo"), method = CalculationMethod.MuslimWorldLeague)
        val store = gregorianFirst(tromso)
        val midsummer = JavaZonedClock(now = { Instant.parse("2026-06-21T12:00:00Z").epochSecond })
        runApp(store, ready = "June 2026", startRoutes = parseStartRoute("prayer:month"), zonedClock = midsummer) {
            assertShown("the sun does not rise or set", substring = true)
            // The month with days that have no times opens at the top, where the way out is, and not on today.
            onNodeWithText("Use the 48th parallel").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.prayer.load(personalData.prayerPlaces) }.polar == PolarChoice.Parallel48 }
            assertMissing("Use the 48th parallel")
            // The table then names the times as those of the parallel: its note is the last item of the list.
            onNode(hasScrollAction()).performScrollToNode(hasText("the 48th parallel", substring = true))
            assertShown("the 48th parallel", substring = true)
        }
    }
}
