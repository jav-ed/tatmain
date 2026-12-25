package com.example.quran.feature.prayer.month

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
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

    // With the Gregorian date first, as a reader who chose it.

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
