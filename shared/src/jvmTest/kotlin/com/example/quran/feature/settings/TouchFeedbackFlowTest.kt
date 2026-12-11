package com.example.quran.feature.settings

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.design.feedback.RecordingHaptics
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** The light vibration (touch feedback): given when an ayah is saved or taken out of the saved ones, off when the reader switched it off, and chosen in the menu. */
@OptIn(ExperimentalTestApi::class)
class TouchFeedbackFlowTest : FlowTest() {
    private val haptics = RecordingHaptics()

    // Holding an ayah makes the platform give its own tick (a long press), which is not ours and is not what these checks are about.
    private fun ourTicks() = haptics.given.filter { it != HapticFeedbackType.LongPress }

    private fun SkikoComposeUiTest.holdTheFirstAyah() =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }

    @Test
    fun savingAnAyahAndTakingItOutEachGiveATick() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), haptic = haptics) {
        holdTheFirstAyah()
        onNodeWithText("Save this ayah").performClick()
        assertEquals(listOf(HapticFeedbackType.ToggleOn), ourTicks())

        // The sheet closed behind the choice, so a second hold opens it again, and the row now takes the ayah out.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Save this ayah").isEmpty() }
        holdTheFirstAyah()
        onNodeWithText("Remove from saved ayat").performClick()
        assertEquals(listOf(HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff), ourTicks())
    }

    @Test
    fun scrollingAndOpeningThingsGivesNoTick() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), haptic = haptics) {
        holdTheFirstAyah()
        assertShown("Save this ayah")
        assertEquals(emptyList(), ourTicks())
    }

    @Test
    fun withTheSwitchOffNothingIsFelt() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(touchFeedback = false)) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), haptic = haptics) {
            holdTheFirstAyah()
            onNodeWithText("Save this ayah").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Save this ayah").isEmpty() }
            // The switch quiets everything that vibrates, the platform's own tick for holding an ayah too.
            assertEquals(emptyList(), haptics.given)
        }
    }

    @Test
    fun theSwitchIsInTheSettingsUnderTouchAndFeedbackAndSaved() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("settings:topics")) {
            assertShown("Light vibration on · celebration off")
            onNodeWithText("Touch and feedback").performScrollTo().performClick()
            onNodeWithText("Light vibration").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { !runBlocking { store.load() }.settings.touchFeedback }
        }
        assertEquals(false, runBlocking { store.load() }.settings.touchFeedback)
    }

    @Test
    fun theCelebrationIsOffUntilTheReaderSwitchesItOnInTheSamePage() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("settings:topics")) {
            onNodeWithText("Touch and feedback").performScrollTo().performClick()
            // The celebration is off, and its switch row turns it on.
            assertEquals(false, runBlocking { store.load() }.settings.celebration)
            onNodeWithText("Celebrate a finished reading day").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.celebration }
        }
        assertEquals(true, runBlocking { store.load() }.settings.celebration)
    }
}
