package com.example.quran.feature.calendar.convert

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The converter as a reader uses it, on a phone whose clock stands still on Sunday 11 October 2026 (the 30th of Rabi' al-Thani 1448 by Umm al-Qura): it opens on today in the calendar
 * the reader put first (the Hijri one until they choose otherwise), the steppers and the year move the date, a switch of the "from" choice carries the day over, and a year the count
 * cannot take is named. The mechanics are tried from the Gregorian date, which the reader of this file's first tests put first.
 */
@OptIn(ExperimentalTestApi::class)
class ConvertFlowTest : FlowTest() {
    private val sunday = FakeZonedClock(Instant.parse("2026-10-11T12:30:00Z").epochSecond)

    private fun gregorianFirst(): SettingsStore = newStore().also { runBlocking { it.calendar.save(CalendarSettings(lead = DateLead.Gregorian)) } }

    @Test
    fun withTheHijriDateFirstTheConverterOpensOnTodayInHijriAndAnswersInGregorian() = runApp(newStore(), ready = "Gregorian date", startRoutes = parseStartRoute("calendar:convert"), zonedClock = sunday) {
        assertShown("Gregorian date")
        assertShown("11 October 2026")
        assertShown("Sunday · Umm al-Qura")
        assertShown("Year (AH)", substring = true)
        // The calendar that comes first comes first among the choices, and the other one is one touch away.
        val chips = onAllNodes(hasText("Hijri") or hasText("Gregorian")).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].first().text }
        assertEquals(listOf("Hijri", "Gregorian"), chips.filter { it == "Hijri" || it == "Gregorian" })
        onNodeWithText("Gregorian").performClick()
        assertShown("Hijri date")
        assertShown("30 Rabi' al-Thani 1448")
    }

    @Test
    fun theCalendarPageLeadsToTheConverterAndItOpensOnToday() = runApp(gregorianFirst(), ready = "Rabi' al-Thani 1448", startRoutes = parseStartRoute("calendar"), zonedClock = sunday) {
        onNodeWithText("Convert a date").performScrollTo().performClick()

        assertShown("Hijri date")
        assertShown("30 Rabi' al-Thani 1448")
        assertShown("October")
    }

    @Test
    fun theDayAndTheMonthStepAndTheAnswerFollows() = runApp(gregorianFirst(), ready = "Hijri date", startRoutes = parseStartRoute("calendar:convert"), zonedClock = sunday) {
        onNodeWithContentDescription("Day later").performClick()
        assertShown("1 Jumada al-Ula 1448")

        onNodeWithContentDescription("Month earlier").performClick()
        assertShown("September")
        assertShown("The date")
    }

    @Test
    fun aSwitchToHijriCarriesTodayOverAndTheAnswerIsTheGregorianDay() = runApp(gregorianFirst(), ready = "Hijri date", startRoutes = parseStartRoute("calendar:convert"), zonedClock = sunday) {
        onNodeWithText("Hijri").performClick()

        assertShown("Gregorian date")
        assertShown("11 October 2026")
        assertShown("Rabi' al-Thani")
        assertShown("Sunday · Umm al-Qura")
    }

    @Test
    fun aYearTheCountCannotTakeIsNamedAndNoAnswerIsShown() = runApp(gregorianFirst(), ready = "Hijri date", startRoutes = parseStartRoute("calendar:convert"), zonedClock = sunday) {
        onNodeWithText("Hijri").performClick()
        onNodeWithContentDescription("Year (AH)").performTextClearance()
        onNodeWithContentDescription("Year (AH)").performTextInput("1700")

        assertShown("The Umm al-Qura count opens the Hijri years 1300 to 1600.")
        assertMissing("Gregorian date")
    }
}
