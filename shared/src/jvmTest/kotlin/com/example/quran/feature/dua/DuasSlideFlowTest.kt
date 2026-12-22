package com.example.quran.feature.dua

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.quran.FlowTest
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/**
 * The duas on a slide of the home (Project_Manag/Docs/Dua/Redesign/pages.md, "The home slide"): today's dua on the deep card and the topics as medallions with their names, one thing to read and a way into
 * each topic. The rows are made up and their places are only numbers; the two topics carry real ids, because the app draws an emblem for each id and stops on one it does not know.
 */
@OptIn(ExperimentalTestApi::class)
class DuasSlideFlowTest : FlowTest() {
    private val file = """
        {"version":2,"categories":[{"id":"essentials","title":"Made up topic"},{"id":"forgiveness-mercy","title":"Another topic"}],"duas":[
            {"id":"one","category":"essentials","title":"Made up one","quran":["2:5-6"]},
            {"id":"two","category":"forgiveness-mercy","title":"Made up two","quran":["2:8"]}]}
    """.trimIndent()

    // The reader put the duas on the slide up, and has slid the home before (so the hint does not stand in the way).
    private fun runSlide(flow: SkikoComposeUiTest.() -> Unit) {
        val store = newStore().also { runBlocking { it.home.save(HomeSettings(hintSeen = true).assign(FingerDirection.Up, HomeContent.Duas)) } }
        runApp(store, ready = "Overview", startRoutes = null, duasFile = file) {
            onRoot().performTouchInput { swipeUp() }
            flow()
        }
    }

    // Which dua is today's depends on the day, so the proof that the card opens a dua is the page of a dua (its way into the reader), not a title.
    @Test
    fun theSlideBringsTodaysDuaAndTheTopicsAndTheCardOpensTheDua() = runSlide {
        assertShown("Today's dua")
        assertShown("Made up topic")
        assertShown("Another topic")

        onNodeWithText("Today's dua").performClick()

        assertShown("Open in the reader")
    }

    @Test
    fun aTopicOfTheSlideOpensItsList() = runSlide {
        onNodeWithText("Another topic").performClick()

        // The list of the topic says how many duas it holds; the slide's own head says two.
        assertShown("1 dua · ", substring = true)
    }
}
