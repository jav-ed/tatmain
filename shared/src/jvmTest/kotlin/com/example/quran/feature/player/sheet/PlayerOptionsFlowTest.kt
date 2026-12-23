package com.example.quran.feature.player.sheet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlaybackSpeed
import com.example.quran.core.audio.sleep.SleepTimer
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.design.components.controls.seek.bar.AYAH_SLIDER_DESCRIPTION
import com.example.quran.core.settings.SettingsStore
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

/** The choices in the player sheet that shape the playing (speed, sleep timer) and the seek bar over the ayat. */
@OptIn(ExperimentalTestApi::class)
class PlayerOptionsFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    private fun runReader(store: com.example.quran.core.settings.SettingsStore = perAyahStore(), flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1"), player = player, flow = flow)

    // The sheet opens on what plays now; the speed and the sleep timer are on its second page, the options.
    private fun SkikoComposeUiTest.openThePlayer(onOptions: Boolean = false) {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 1 of 7 · ", substring = true)
        onNodeWithText("Ayah 1 of 7 · ", substring = true).performClick()
        assertShown("Ayah 1 of 7")
        if (onOptions) onNodeWithText("Options").performClick()
    }

    // The sheet's slider is the last of two: while a surah is recited the reader under the sheet shows its own ayah slider too (2026-12-03).
    private fun SkikoComposeUiTest.slider() = onAllNodes(hasContentDescription(AYAH_SLIDER_DESCRIPTION)).onLast()

    @Test
    fun aSpeedIsChosenSavedAndHandedToThePlayer() {
        val store = newStore()
        runReader(store) {
            openThePlayer(onOptions = true)

            onNodeWithText("1.25×").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.speed == PlaybackSpeed.Brisk }
            assertEquals(1.25f, engine.playbackSpeed)
        }
    }

    // The head stands on the home's picture by default (owner, 2026-12-05); the switch in Options gives the paper back, and the choice is kept.
    @Test
    fun theHomesPictureBehindTheHeadIsTurnedOffAndSaved() {
        val store = newStore()
        runReader(store) {
            openThePlayer(onOptions = true)

            scrollToTheEndAndClick("The home's picture")

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { !runBlocking { store.load() }.settings.playerScene }
        }
    }

    @Test
    fun aSleepTimerIsSetAndCancelled() = runReader {
        openThePlayer(onOptions = true)

        scrollToTheEndAndClick("10 min")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { player.sleepTimer.value is SleepTimer.Counting }
        assertEquals(10, assertIs<SleepTimer.Counting>(player.sleepTimer.value).minutes)
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Pauses in", substring = true)).fetchSemanticsNodes().isNotEmpty() }

        scrollToTheEndAndClick("Cancel the timer")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { player.sleepTimer.value == SleepTimer.Off }
        assertMissing("Cancel the timer")
    }

    @Test
    fun theSleepTimerCanWaitForTheEndOfTheSurah() = runReader {
        openThePlayer(onOptions = true)

        onNodeWithText("End of surah").performScrollTo().performClick()

        assertShown("Stops at the end of this surah.")
        assertEquals(SleepTimer.AtEndOfSurah, player.sleepTimer.value)
        scrollToTheEndAndClick("Cancel the timer")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { player.sleepTimer.value == SleepTimer.Off }
    }

    @Test
    fun theSeekBarTellsTheAyahAndTheScreenReaderCanMoveIt() = runReader {
        openThePlayer()
        slider().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ayah 1 of 7"))

        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }

        assertShown("Ayah 4 of 7")
        assertEquals(3, engine.index)
    }

    @Test
    fun aTapOnTheMiddleOfTheSeekBarGoesToTheMiddleAyah() = runReader {
        openThePlayer()

        slider().performTouchInput { click(Offset(width / 2f, centerY)) }

        assertShown("Ayah 4 of 7")
        assertEquals(3, engine.index)
    }

    @Test
    fun aDragMovesTheThumbAndNamesTheAyahButOnlyTheEndOfTheDragMovesTheRecitation() = runReader {
        openThePlayer()

        // The finger stays down between the two calls: the sheet shows the ayah under it, the recitation has not moved.
        slider().performTouchInput {
            down(Offset(1f, centerY))
            moveTo(Offset(width - 1f, centerY))
        }
        assertShown("Ayah 7 of 7")
        assertEquals(0, engine.index, "The recitation stays where it is while the finger moves")

        slider().performTouchInput { up() }

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.index == 6 }
        assertShown("Ayah 7 of 7")
    }
}
