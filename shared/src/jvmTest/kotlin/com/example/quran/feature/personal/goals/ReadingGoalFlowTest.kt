package com.example.quran.feature.personal.goals

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.AyahRef
import com.example.quran.core.personal.ReadingGoal
import com.example.quran.core.time.CalendarDay
import com.example.quran.navigation.parseStartRoute
import com.example.quran.utcToday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The reading goal (feature P6) through the whole app: choosing a goal, marking the portion, taking marks back, changing and stopping it, and the finish.
 * Only places, numbers and the reader's choices are looked at, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class ReadingGoalFlowTest : FlowTest() {
    private val numbering = AyahNumbering(
        TanzilMetadataParser.parse(File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true)),
    )

    private fun goal() = runBlocking { personalData.readingGoal().first() }
    private fun days() = runBlocking { personalData.readingDays().first() }

    @Test
    fun theMainMenuLeadsToTheGoalPageWhichOffersTheChoices() = runApp(newStore()) {
        backToMainMenu()
        onNodeWithText("Reading goal").performScrollTo().performClick()
        assertShown("Duration")
        assertShown("208 ayat a day")
        onNodeWithText("60 days").performClick()
        assertShown("104 ayat a day")
        onNodeWithText("A year").performClick()
        assertShown("18 ayat a day")
    }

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
    fun aGoalOfTheReadersOwnNumberCanBeStepped() = runApp(newStore(), ready = "Duration", startRoutes = parseStartRoute("goal")) {
        onNodeWithText("Daily amount").performClick()
        assertShown("10 ayat a day")
        onNodeWithContentDescription("More ayat per day").performClick()
        assertShown("15 ayat a day")
        onNodeWithText("Duration").performClick()
        onNodeWithText("60 days").performClick()
        assertShown("104 ayat a day")
        onNodeWithText("Daily amount").performClick()
        assertShown("15 ayat a day")
        onNodeWithContentDescription("Fewer ayat per day").performClick()
        onNodeWithContentDescription("Fewer ayat per day").performClick()
        assertShown("7 ayat a day")

        onNodeWithText("Start this goal").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { goal()?.ayahsPerDay == 7 }
    }

    @Test
    fun aGoalCanStartFromWhereTheReaderIsReading() {
        val store = newStore()
        runBlocking { store.savePosition(AyahRef(18, 10)) }
        runApp(store, ready = "Duration", startRoutes = parseStartRoute("goal")) {
            // Ten ayat a day keep the portion inside one surah, so its words are the short form.
            onNodeWithText("Daily amount").performClick()
            onNodeWithText("From where I am").performClick()
            assertShown("Al-Kahf · ayah 10")
            onNodeWithText("Start this goal").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { goal() != null }
            assertEquals(numbering.indexOf(AyahRef(18, 10)), goal()?.startIndex)
            assertShown("Al-Kahf")
            assertShown("Ayat 10 to 19 · 10 ayat")
        }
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
    fun theFinishDayIsShownInWordsWithInshallah() {
        runBlocking { personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 100, startIndex = 0, startedOn = utcToday())) }
        runApp(newStore(), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            // 6,236 ayat at 100 a day take 63 days, today is the first of them. The Hijri date leads (the default) and the Gregorian one is beside it in the words the page always had.
            val finish = utcToday() + 62
            val lines = CalendarSettings().dateLines(CalendarDay.fromEpochDay(finish))
            assertEquals(com.example.quran.core.model.EpochDay.text(finish), lines.other)
            assertShown("At this pace you inshallah finish on ${lines.lead} (${lines.other}).")
        }
    }

    @Test
    fun anOpenPortionOpensTheReaderAtItsFirstAyah() {
        runBlocking { personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 50, startIndex = numbering.indexOf(AyahRef(18, 10)), startedOn = utcToday())) }
        runApp(newStore(), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("Open in the reader").performClick()
            assertShown("18. Al-Kahf")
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
    fun changingTheGoalCanBeCancelled() {
        runBlocking { personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday())) }
        runApp(newStore(), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("Change the goal").performClick()
            onNodeWithText("Cancel").performClick()
            assertShown("Today's portion")
            assertEquals(104, goal()?.ayahsPerDay)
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

    @Test
    fun aFinishedGoalSaysSoAndOffersANewOne() {
        runBlocking {
            personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 208, startIndex = 0, startedOn = utcToday() - 30))
            personalData.setReadingDay(utcToday() - 1, 6200)
            personalData.setReadingDay(utcToday(), 36)
        }
        runApp(newStore(), ready = "Reading goal", startRoutes = parseStartRoute("goal")) {
            assertShown("Alhamdulillah, you read the whole Quran with this goal. May Allah put baraka in it.")
            assertShown("6,236 of 6,236 ayat in all · 100 percent")

            onNodeWithText("Start a new goal").performClick()
            assertShown("Duration")
        }
    }

    // ---- The celebration (an option, off unless the reader switched it on) ----

    private fun androidx.compose.ui.test.SkikoComposeUiTest.celebrations() =
        onAllNodes(androidx.compose.ui.test.hasTestTag(CELEBRATION_TAG)).fetchSemanticsNodes().size

    private fun storeWithCelebration(on: Boolean) = newStore().also { runBlocking { it.saveSettings(com.example.quran.core.settings.ReadingSettings(celebration = on)) } }

    @Test
    fun aDayThatIsMarkedHereIsCelebratedWhenTheReaderChoseIt() {
        runBlocking { personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday())) }
        runApp(storeWithCelebration(on = true), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            assertEquals(0, celebrations(), "the rosette was there before anything was read")
            onNodeWithText("I read this portion").performClick()
            assertShown("Mashallah, today's portion is done.")
            assertEquals(1, celebrations())

            // Taking the marks back takes the rosette away with them.
            onNodeWithText("Take today's marks back").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { celebrations() == 0 }
        }
    }

    @Test
    fun withoutTheChoiceNothingIsCelebrated() {
        runBlocking { personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday())) }
        runApp(storeWithCelebration(on = false), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("I read this portion").performClick()
            assertShown("Mashallah, today's portion is done.")
            assertEquals(0, celebrations())
        }
    }

    @Test
    fun aDayThatWasAlreadyDoneWhenThePageOpenedIsNotCelebratedAgain() {
        runBlocking {
            personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 104, startIndex = 0, startedOn = utcToday()))
            personalData.setReadingDay(utcToday(), 104)
        }
        runApp(storeWithCelebration(on = true), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            assertShown("Mashallah, today's portion is done.")
            assertEquals(0, celebrations())
        }
    }

    @Test
    fun theLastPortionOfAGoalIsCelebratedToo() {
        runBlocking {
            personalData.setReadingGoal(ReadingGoal(ayahsPerDay = 208, startIndex = 0, startedOn = utcToday() - 30))
            personalData.setReadingDay(utcToday() - 1, 6200)
        }
        runApp(storeWithCelebration(on = true), ready = "Today's portion", startRoutes = parseStartRoute("goal")) {
            onNodeWithText("I read this portion").performClick()
            assertShown("Alhamdulillah, you read the whole Quran with this goal. May Allah put baraka in it.")
            assertEquals(1, celebrations())
        }
    }
}
