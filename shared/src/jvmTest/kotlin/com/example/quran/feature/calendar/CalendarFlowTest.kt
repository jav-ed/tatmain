package com.example.quran.feature.calendar

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The calendar pages as a reader uses them, with a clock that stands still on a phone set to UTC so the days are the same on every machine: the month on the day of today, the
 * moving between months, a day tapped, the days that matter, the choice of the count and the adjustment and what they do to the dates, and the page for a day the count cannot answer.
 * The dates themselves are proven in the core tests against two independent witnesses.
 */
@OptIn(ExperimentalTestApi::class)
class CalendarFlowTest : FlowTest() {
    private fun clockAt(moment: String) = FakeZonedClock(Instant.parse(moment).epochSecond)

    // Sunday 11 October 2026 is 30 Rabi' al-Thani 1448 by Umm al-Qura, the last day of the month.
    private val sunday = clockAt("2026-10-11T12:30:00Z")

    private fun SettingsStore.saved(): CalendarSettings = runBlocking { calendar.load() }

    private fun SkikoComposeUiTest.waitForSaved(store: SettingsStore, what: String, check: (CalendarSettings) -> Boolean) {
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { check(store.saved()) }
        assertTrue(check(store.saved()), what)
    }

    @Test
    fun theCountAndTheAdjustmentAreSavedAndChangeTheDateEverywhere() {
        val store = newStore()
        runApp(store, ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
            onNodeWithContentDescription("Calendar settings").performClick()
            assertShown("Today is 30 Rabi' al-Thani 1448 in this count.")
            assertShown("The date changes at midnight, like the date on your phone", substring = true)
            // The adjustment is a stepper along earlier and later: the right button moves the dates a day later, which the converter signs as -1.
            onNodeWithContentDescription("One day later").performScrollTo().performClick()
            waitForSaved(store, "a country that begins a month a day after the count is -1") { it.adjustmentDays == -1 }
            assertShown("1 day later")
            assertShown("Today is 29 Rabi' al-Thani 1448 in this count.")

            onNodeWithText("Tabular, civil").performScrollTo().performClick()
            waitForSaved(store, "the tabular count is saved") { it.count == HijriCount.TabularCivil }
            val expected = HijriConverter.toHijri(CalendarDay(2026, 10, 11), HijriCount.TabularCivil, -1).date
            assertShown("Today is $expected in this count.")

            onNodeWithText("Saturday").performScrollTo().performClick()
            waitForSaved(store, "the week begins on Saturday") { it.weekStart == WeekStart.Saturday }

            onNodeWithContentDescription("Back").performClick()
            // The panel of the selected day says the Hijri date as the title (it is the calendar that comes first) and the Gregorian date with the count and the adjustment under it.
            assertDescribed("Today, Sunday, $expected, 11 October 2026 · Tabular, civil · 1 day later")
        }
    }
}
