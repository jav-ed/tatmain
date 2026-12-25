package com.example.quran.feature.personal.goals

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.personal.ReadingGoal
import com.example.quran.navigation.parseStartRoute
import com.example.quran.utcToday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The reading goal (feature P6) through the whole app: choosing a goal, marking the portion, taking marks back, changing and stopping it, and the finish.
 * Only places, numbers and the reader's choices are looked at, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class ReadingGoalFlowTest : FlowTest() {

    private fun goal() = runBlocking { personalData.readingGoal().first() }
    private fun days() = runBlocking { personalData.readingDays().first() }

    @Test
    fun aGoalIsStartedFromTheBeginningAndOffersTodaysPortion() = runApp(newStore(), ready = "Duration", startRoutes = parseStartRoute("goal")) {
        onNodeWithText("60 days").performClick()
        onNodeWithText("Start this goal").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { goal() != null }
        assertEquals(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = goal()!!.startedOn), goal())
        assertShown("Today's portion")
        assertShown("Al-Faatiha 1:1 to Al-Baqara 2:97")
        assertShown("104 ayat")
        assertShown("0 of 6,236 ayat in all · 0 percent")
    }

    @Test
    fun markingThePortionMovesTheBarAndSaysSoAndTheMarksCanBeTakenBack() {
        runBlocking { personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday())) }
        runApp(newStore(), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("I read this portion").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { days().values.sum() == 104 }
            assertShown("Mashallah, today's portion is done.")
            assertShown("104 of 6,236 ayat in all · 1 percent")
            // The next portion carries on after the first one, and another can be read the same day.
            assertShown("I read another portion")

            onNodeWithText("Take today's marks back").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { days().isEmpty() }
            assertShown("0 of 6,236 ayat in all · 0 percent")
            assertShown("I read this portion")
        }
    }

    @Test
    fun changingTheGoalBeginsAFreshCountAfterAWarning() {
        runBlocking {
            personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday()))
            personalData.setReadingDay(utcToday(), 104)
        }
        runApp(newStore(), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("Change the goal").performClick()
            assertShown("Starting a new goal clears your current progress.")

            onNodeWithText("90 days").performClick()
            onNodeWithText("Start this goal").performClick()

            // The goal and the cleared marks are one transaction, but this test reads them on another thread of the same connection and can see the goal first: it waits for both.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { goal()?.ayahsPerDay == 70 && days().isEmpty() }
            assertEquals(emptyMap(), days())
            assertShown("0 of 6,236 ayat in all · 0 percent")
        }
    }

    @Test
    fun aGoalIsStoppedOnlyAfterTheQuestionIsAnsweredYes() {
        runBlocking {
            personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday()))
            personalData.setReadingDay(utcToday(), 104)
        }
        runApp(newStore(), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("Stop this goal").performClick()
            assertShown("Stop this goal? Your marks go with it.")
            onNodeWithText("Keep").performClick()
            assertEquals(104, goal()?.ayahsPerDay)

            onNodeWithText("Stop this goal").performClick()
            onNodeWithText("Stop goal").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { goal() == null }
            assertNull(goal())
            assertEquals(emptyMap(), days())
            assertShown("Duration")
        }
    }

    // ---- The celebration (an option, off unless the reader switched it on) ----
}
