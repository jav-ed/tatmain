package com.example.quran.feature.player

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Listening to a chosen run of ayat, one ayah alone, and a run again and again (A8), through the reader and the player sheet. */
@OptIn(ExperimentalTestApi::class)
class RangePlayFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    private fun runReader(store: com.example.quran.core.settings.SettingsStore = newStore(), flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player, flow = flow)

    // The ayat of the reader are the ones with a long click, so the n-th of them is the n-th ayah in view.
    private fun SkikoComposeUiTest.ayah(index: Int) = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[index]

    private fun SkikoComposeUiTest.chooseRangeToTheNextAyah() {
        ayah(0).performTouchInput { longClick() }
        onNodeWithText("Choose a range from here").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Choose a range from here").isEmpty() }
        ayah(1).performClick()
        assertShown("Ayat 34 to 35")
    }

    @Test
    fun theRangeBarPlaysOnlyTheChosenAyahsAndEndsTheChoosing() = runReader {
        chooseRangeToTheNextAyah()

        onNodeWithText("Listen").performClick()

        assertShown("Ayah 34 of 286 · ", substring = true)
        assertEquals(listOf("002034.mp3", "002035.mp3"), engine.files.map { it.substringAfterLast('/') })
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayat 34 to 35").isEmpty() }
    }

    @Test
    fun holdingAnAyahOffersToListenToItAlone() = runReader {
        ayah(0).performTouchInput { longClick() }

        onNodeWithContentDescription("Listen to this ayah only").performClick()

        assertShown("Ayah 34 of 286 · ", substring = true)
        assertEquals(1, engine.files.size)
        assertTrue(engine.files.single().endsWith("002034.mp3"))
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Listen to this ayah only").isEmpty() }
    }

    @Test
    fun aRangeThatRepeatsSaysWhichRoundItIsIn() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(repeatRange = RepeatTimes.Twice)) }
        runReader(store) {
            chooseRangeToTheNextAyah()
            onNodeWithText("Listen").performClick()
            assertShown("Ayah 34 of 286 · ", substring = true)
            assertEquals(4, engine.files.size)

            onNodeWithText("Ayah 34 of 286 · ", substring = true).performClick()
            assertShown("Ayah 34, in the range 34 to 35 · round 1 of 2")
            // The options are the second page of the sheet.
            onNodeWithText("Options").performClick()
            assertShown("Play a range, a page or a juz")
        }
    }

    @Test
    fun theRepeatOfARangeIsChosenInThePlayerSheetAndSaved() {
        val store = newStore()
        runReader(store) {
            ayah(0).performTouchInput { longClick() }
            onNodeWithContentDescription("Listen to this ayah only").performClick()
            assertShown("Ayah 34 of 286 · ", substring = true)
            onNodeWithText("Ayah 34 of 286 · ", substring = true).performClick()
            onNodeWithText("Options").performClick()
            assertShown("Play a range, a page or a juz")

            // The same choices are offered for each ayah, so the second "3×" is the one for a range.
            // The sheet scrolls, and the option may sit below its fold.
            onAllNodes(hasText("3×"))[1].performScrollTo().performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.repeatRange == RepeatTimes.ThreeTimes }
        }
    }
}
