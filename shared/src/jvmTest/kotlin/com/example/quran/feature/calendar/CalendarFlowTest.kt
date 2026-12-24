package com.example.quran.feature.calendar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import com.example.quran.FlowTest
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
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

    private fun storeWith(settings: CalendarSettings): SettingsStore = newStore().also { runBlocking { it.calendar.save(settings) } }

    private fun SettingsStore.saved(): CalendarSettings = runBlocking { calendar.load() }

    private fun SkikoComposeUiTest.waitForSaved(store: SettingsStore, what: String, check: (CalendarSettings) -> Boolean) {
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { check(store.saved()) }
        assertTrue(check(store.saved()), what)
    }

    @Test
    fun theMainMenuHasTheCalendarAndItOpensOnTheMonthOfToday() = runApp(newStore(), zonedClock = sunday) {
        backToMainMenu()
        onNodeWithText("Calendar").performClick()

        assertShown("Rabi' al-Thani 1448")
        // The day stands in the sky as one large number, so its whole date is said to a screen reader in one piece.
        assertDescribed("Today, Sunday, 30 Rabi' al-Thani 1448, 11 October 2026 · Umm al-Qura")
        // How long it is until Ramadan is there without a swipe (owner, 2026-12-24).
        assertDescribed("Ramadan inshallah in 120 days")
        assertShown("Coming days")
        assertShown("Laylat al-Raghaib")
        assertDescribed("in 61 days", substring = true)
        assertShown("All the days that matter")
        assertDescribed("Calendar settings")
    }

    @Test
    fun theNamesBesideTheMonthLeadThereWithTheSameDayAndTodayBringsTheReaderBack() = runApp(newStore(), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        onNodeWithContentDescription("Next month, Jumada al-Ula").performScrollTo().performClick()
        assertShown("Jumada al-Ula 1448")
        // The 30th stays the 30th, or the last day of a month of 29 days.
        assertDescribed("30 Jumada al-Ula 1448", substring = true)

        onNodeWithContentDescription("Previous month, Rabi' al-Thani").performClick()
        assertDescribed("Today, Sunday, 30 Rabi' al-Thani 1448", substring = true)
        onNodeWithContentDescription("Previous month, Rabi' al-Awwal").performClick()
        assertShown("Rabi' al-Awwal 1448")

        onNodeWithText("Today").performClick()
        assertDescribed("Today, Sunday, 30 Rabi' al-Thani 1448", substring = true)
        assertMissing("Today", substring = false)
    }

    @Test
    fun aDayThatIsTappedIsSelectedAndSaysItsDatesInBothCalendars() = runApp(newStore(), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        onNodeWithContentDescription("Sunday 4 October 2026, 23 Rabi' al-Thani 1448").performScrollTo().performClick()
        assertDescribed("Sunday, 23 Rabi' al-Thani 1448, 4 October 2026 · Umm al-Qura")
        assertShown("Today")
    }

    @Test
    fun aDayThatMattersIsNamedWithTheSourcesNoteAndALongerTextBehindReadMore() {
        // Thursday 5 March 2026 is in Ramadan 1447; the 1st of the month is Wednesday 18 February and the 21st, the first of the nights Laylat al-Qadr may be, is Tuesday 10 March.
        runApp(newStore(), ready = "Ramadan 1447", startRoutes = parseStartRoute("calendar"), zonedClock = clockAt("2026-03-05T12:30:00Z")) {
            onNodeWithContentDescription("Tuesday 10 March 2026, 21 Ramadan 1447, Laylat al-Qadr").performScrollTo().performClick()
            assertShown("Laylat al-Qadr")
            assertShown("21, 23, 25, 27 or 29 Ramadan")
            assertShown("Most often 23 for Shia and 27 for Sunni")
            assertShown("The date follows your count, Umm al-Qura.")
            assertMissing("The sources give more than one date", substring = true)
            onNodeWithText("Read more").performScrollTo().performClick()
            assertShown("The sources give more than one date for this day", substring = true)
        }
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

    @Test
    fun theChoicesComeBackWhenTheAppStartsAgain() = runApp(storeWith(CalendarSettings(HijriCount.TabularAstronomical, 2, WeekStart.Sunday)), ready = "Calendar settings", startRoutes = parseStartRoute("calendar:settings"), zonedClock = sunday) {
        val expected = HijriConverter.toHijri(CalendarDay(2026, 10, 11), HijriCount.TabularAstronomical, 2).date
        assertShown("Today is $expected in this count.")
        assertShown("The same fixed rule, with the first year beginning a day earlier", substring = true)
        // The chosen way of counting is told to a screen reader too, not only by the colour of its name and the tick of its ring.
        onNodeWithText("Tabular, astronomical").assertIsSelected()
        onNodeWithText("Umm al-Qura").assertIsNotSelected()
        // The saved adjustment is the value the stepper opens on, said in words.
        assertShown("2 days earlier")
    }

    @Test
    fun theDaysThatMatterOfAYearAreListedWithTheirDatesAndTheYearMoves() = runApp(newStore(), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        onNodeWithText("All the days that matter").performScrollTo().performClick()
        assertShown("1448 AH")
        assertShown("Islamic New Year")
        assertDescribed("Islamic New Year, 1 Muharram, 16 Jun, Over", substring = true)
        assertShown("Hajj")
        assertDescribed("Hajj, 8 Dhul Hijjah, 14 to 19 May", substring = true)
        assertDescribed("Days 8 to 13", substring = true)
        onNodeWithContentDescription("Next year").performClick()
        assertShown("1449 AH")
        onNodeWithContentDescription("Previous year").performClick()
        onNodeWithContentDescription("Previous year").performClick()
        assertShown("1447 AH")
    }

    @Test
    fun thePrayerPageShowsTheDateInTheReadersCountAndOpensTheCalendar() {
        val place = runBlocking { WorldPlaces.load() }.search("makkah").single()
        val store = storeWith(CalendarSettings(adjustmentDays = -1)).also { runBlocking { it.prayer.save(PrayerSettings(place = place, method = CalculationMethod.UmmAlQura)) } }
        // Friday 9 October 2026 is 28 Rabi' al-Thani 1448; with a country that begins the months a day later it is the 27th.
        runApp(store, ready = "Maghrib", startRoutes = parseStartRoute("prayer"), zonedClock = clockAt("2026-10-09T12:30:00Z")) {
            assertShown("Friday, 27 Rabi' al-Thani 1448")
            assertShown("9 October 2026 · Umm al-Qura · 1 day later")
            onNodeWithText("Friday, 27 Rabi' al-Thani 1448").performClick()
            assertShown("Calendar")
            assertDescribed("Today, Friday, 27 Rabi' al-Thani 1448", substring = true)
        }
    }

    @Test
    fun aDayTheCountCannotAnswerGetsItsMessageAndTheWayToAnotherCount() {
        val store = newStore()
        // 1 January 1800 is before the table of Umm al-Qura, which begins in 1300 AH (1882), and a tabular count can answer it.
        runApp(store, ready = "This day is outside the count", startRoutes = parseStartRoute("calendar"), zonedClock = clockAt("1800-01-01T12:30:00Z")) {
            assertTrue(onAllNodesWithText("1300 to 1600", substring = true).isNotEmpty(), "the message names the range of the table")
            assertShown("Back to today")
            assertEquals(1, onAllNodesWithText("1300 to 1600", substring = true).size, "the coming days do not say it a second time")
            assertEquals(0, onAllNodesWithContentDescription("Next month", substring = true).size, "there is no month to move to")
            onNodeWithText("Change the way of counting").performClick()
            onNodeWithText("Tabular, civil").performScrollTo().performClick()
            waitForSaved(store, "the tabular count is saved") { it.count == HijriCount.TabularCivil }
            onNodeWithContentDescription("Back").performClick()
            val lines = DateLines.of(CalendarDay(1800, 1, 1), HijriConverter.toHijri(CalendarDay(1800, 1, 1), HijriCount.TabularCivil).date, DateLead.Hijri)
            assertDescribed("Today, ${lines.weekday}, ${lines.lead}, ${lines.other} · Tabular, civil")
        }
    }

    @Test
    fun withTheGregorianDateFirstTheDayPanelLeadsWithItAndTheHijriDateFollows() = runApp(storeWith(CalendarSettings(lead = DateLead.Gregorian)), ready = "October 2026", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        assertDescribed("Today, Sunday, 11 October 2026, 30 Rabi' al-Thani 1448 · Umm al-Qura")
    }

    @Test
    fun aSwipeOnTheSkyShowsTheDaysLeftAndTheNamesSwitchTheDay() = runApp(newStore(), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        onNodeWithContentDescription("Ramadan inshallah in 120 days").performTouchInput { swipeLeft() }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Ramadan inshallah in 120 days, Monday 8 February 2027").isNotEmpty() }
        onNodeWithText("Eid al-Fitr").performClick()
        assertDescribed("Eid al-Fitr inshallah in 149 days", substring = true)
    }

    @Test
    fun aSwipeOnTheDaysTurnsTheMonth() = runApp(newStore(), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        onNodeWithContentDescription("Sunday 4 October 2026, 23 Rabi' al-Thani 1448").performScrollTo().performTouchInput { swipe(center, center - Offset(width * 5f, 0f), 200) }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Jumada al-Ula 1448").isNotEmpty() }
    }

    @Test
    fun theMoonOverEveryDayIsAChoiceThatIsSaved() {
        val store = newStore()
        runApp(store, ready = "Calendar settings", startRoutes = parseStartRoute("calendar:settings"), zonedClock = sunday) {
            onNodeWithText("A moon over every day").performScrollTo().performClick()
            waitForSaved(store, "the moons are on") { it.dayMoons }
        }
    }

    @Test
    fun theCalendarThatComesFirstIsChosenOnTheSettingsPageAndSaved() {
        val store = newStore()
        runApp(store, ready = "Calendar settings", startRoutes = parseStartRoute("calendar:settings"), zonedClock = sunday) {
            assertShown("The calendar that comes first")
            assertShown("Sunday, 30 Rabi' al-Thani 1448")
            assertShown("11 October 2026")
            onNodeWithText("Gregorian").performClick()
            waitForSaved(store, "the Gregorian date comes first") { it.lead == DateLead.Gregorian }
            assertShown("Sunday, 11 October 2026")
            assertShown("30 Rabi' al-Thani 1448")
            onNodeWithText("Hijri").performClick()
            waitForSaved(store, "the Hijri date comes first again") { it.lead == DateLead.Hijri }
            assertShown("Sunday, 30 Rabi' al-Thani 1448")
        }
    }

    @Test
    fun theSettingsMenuHasACalendarRowThatSaysWhatComesFirstAndOpensTheChoices() = runApp(newStore(), ready = "Settings", startRoutes = parseStartRoute("settings:topics"), zonedClock = sunday) {
        assertShown("Prayer and calendar")
        onNodeWithText("Calendar").performScrollTo()
        assertShown("Hijri first · Umm al-Qura")
        onNodeWithText("Calendar").performClick()
        assertShown("The calendar that comes first")
    }
}
