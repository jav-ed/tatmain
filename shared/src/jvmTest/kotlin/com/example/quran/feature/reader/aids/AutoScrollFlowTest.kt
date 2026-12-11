package com.example.quran.feature.reader.aids

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The auto-scroll of the reader (R13): there only with a speed chosen, paused until started, moving the text, paused by the same button. */
@OptIn(ExperimentalTestApi::class)
class AutoScrollFlowTest : FlowTest() {
    // How far the list is scrolled, as the list itself tells a screen reader: it grows as the text moves on.
    private fun SkikoComposeUiTest.scrolledTo(): Float =
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    @Test
    fun withoutASpeedThereIsNoButton() {
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            assertEquals(0, onAllNodesWithContentDescription("Start auto-scroll").size)
        }
    }

    @Test
    fun theTextStaysStillUntilTheButtonIsPressedAndStopsMovingWhenItIsPressedAgain() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(autoScroll = AutoScrollSpeed.Fast)) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            assertDescribed("Start auto-scroll")
            val before = scrolledTo()
            mainClock.advanceTimeBy(1_000)
            assertEquals(before, scrolledTo(), "the text moved before the button was pressed")

            // A scrolling that asks for a new frame all the time never lets the test go idle, so from here on the clock is moved by hand.
            mainClock.autoAdvance = false
            onNodeWithContentDescription("Start auto-scroll").performClick()
            mainClock.advanceTimeBy(200)
            assertDescribed("Pause auto-scroll")
            mainClock.advanceTimeBy(1_000)
            assertNotEquals(before, scrolledTo(), "the text did not move after the button was pressed")

            onNodeWithContentDescription("Pause auto-scroll").performClick()
            mainClock.advanceTimeBy(200)
            assertDescribed("Start auto-scroll")
            val stopped = scrolledTo()
            mainClock.advanceTimeBy(1_000)
            assertEquals(stopped, scrolledTo(), "the text kept moving after the pause")
        }
    }
}
