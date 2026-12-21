package com.example.quran

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.components.controls.buttons.CHANGE_VIEW
import com.example.quran.core.design.components.controls.seek.edge.EDGE_SLIDER_TAG
import com.example.quran.core.design.components.controls.seek.edge.EDGE_LENS_TAG
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.settings.DEFAULT_RECITER_ID
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The settings page with a row for each choice, reached from the reader too, and the quick scroll of the reader. */
@OptIn(ExperimentalTestApi::class)
class MenuAndScrollFlowTest : FlowTest() {
    @Test
    fun theReadingPageLeadsToTheSettingsWithARowForEachChoiceAndItsCurrentValue() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
        // The reader has no gear on its bar: the gear is on the page that "Aa" opens.
        onNodeWithContentDescription(CHANGE_VIEW).performClick()
        onNodeWithContentDescription("All settings").performClick()

        assertShown("Reciter")
        assertShown(Reciters.byId(DEFAULT_RECITER_ID).name)
        assertShown("Theme")
        assertShown("Text size")
        assertShown("Arabic 32 · translation 17")
        assertShown("Translation")
        // The way to the page of all the reading choices is a link under the groups, worded by what it opens.
        assertShown("All reading settings")
    }

    @Test
    fun settingsSearchKeepsItsPlaceAndOnlyOffersActionsThisPhoneCanUse() =
        runApp(newStore(), ready = "Settings", startRoutes = parseStartRoute("settings:topics")) {
            val search = onNode(hasSetTextAction() and hasContentDescription("Search settings"))
            search.performTextInput("ADHAN")
            assertShown("No matching settings")
            assertMissing("Call to prayer")
            onNodeWithText("Show all settings").performClick()
            assertShown("Reading aids")

            search.performTextInput("prayer clock")
            assertShown("Prayer times")
            assertMissing("Reading aids")
            onNodeWithText("Prayer times").performClick()
            assertShown("Choose your place")
            systemBack()
            assertShown("Prayer times")
            assertMissing("Reading aids")
            search.performTextClearance()
            assertShown("Reading aids")
        }

    @Test
    fun theReciterRowOpensThePageOfTheRecitersWhereAVoiceIsChosenOnItsOwnPage() {
        val store = newStore()
        runApp(store) {
            openSettingsFromAllSurahs()
            onNodeWithText("Reciter").performScrollTo().performClick()

            // The page of the reciters shows every voice, a tap on one opens its page and the choice is made there.
            onNodeWithText("Mahmoud Khalil Al-Husary").performClick()
            onNodeWithText("Use this reciter").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.reciterId == Reciters.Husary.id }
            // The settings page shows the new choice when the reader comes back to it, one page back for the reciter and one more for the reciters.
            onNodeWithContentDescription("Back").performClick()
            onNodeWithContentDescription("Back").performClick()
            assertShown("Mahmoud Khalil Al-Husary")
        }
    }

    @Test
    fun theThemeRowOpensAPageWhereTheThemeIsChosen() {
        val store = newStore()
        runApp(store) {
            openSettingsFromAllSurahs()
            onNodeWithText("Theme").performScrollTo().performClick()

            onNodeWithText("Night").performScrollTo().performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.darkTheme == AppTheme.Night }
        }
    }

    @Test
    fun theTextSizeRowOpensAPageWithTheSteppers() {
        val store = newStore()
        runApp(store) {
            openSettingsFromAllSurahs()
            onNodeWithText("Text size").performScrollTo().performClick()
            assertShown("Arabic size")

            onNodeWithContentDescription("Increase Arabic size").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.arabicSize == 34f }
        }
    }

    @Test
    fun theViewPageChoosesLineSpacingIndependentlyOfSize() {
        val store = newStore()
        runApp(store) {
            openSettingsFromAllSurahs()
            onNodeWithText("Reading layout").performScrollTo().performClick()
            assertShown("Line spacing")

            onNodeWithText("Roomy").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.lineSpacing == com.example.quran.core.design.typography.LineSpacing.Roomy }
            systemBack()
            assertShown("Stacked · Roomy spacing")
            // Only the spacing changed: the sizes are where they were.
            assertEquals(32f, runBlocking { store.load() }.settings.arabicSize)
        }
    }

    // What the edge slider says to a screen reader: "Ayah 143 of 286".
    private fun SkikoComposeUiTest.edgeSays(): String? =
        onAllNodes(hasTestTag(EDGE_SLIDER_TAG)).fetchSemanticsNodes().firstOrNull()?.config?.getOrNull(SemanticsProperties.StateDescription)

    private fun SkikoComposeUiTest.lensShown() = onAllNodes(hasTestTag(EDGE_LENS_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theEdgeThumbGoesThroughTheAyatOfOneSurahAndStopsAtItsEnd() {
        // The name of the surah is read on the bar after the thumb lets go, so the capsules must not step away (the focus mode is on unless the reader turns it off, 2026-12-11).
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(focusMode = false)) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:1")) {
            // The thumb shows while the list moves.
            onRoot().performTouchInput { swipeUp() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { edgeSays() != null }

            // A finger on the edge, halfway down its short track, takes the ayah there, about halfway through 286; the lens of the player bar stands above it while it holds.
            onNode(hasTestTag(EDGE_SLIDER_TAG)).performTouchInput {
                down(Offset(centerX, height * 0.5f))
                moveTo(Offset(centerX, height * 0.6f))
            }
            waitForIdle()
            assertTrue(lensShown(), "the lens did not show while the finger held the edge")
            val halfway = checkNotNull(edgeSays()).removePrefix("Ayah ").substringBefore(" of").toInt()
            assertTrue(halfway in 100..230, "the middle of the track should be about the middle of 286 ayat, it said ayah $halfway")

            // Far past the foot of the track: it stops at the last ayah of the surah and never goes on into the next one.
            onNode(hasTestTag(EDGE_SLIDER_TAG)).performTouchInput { moveTo(Offset(centerX, height * 4f)) }
            waitForIdle()
            assertEquals("Ayah 286 of 286", edgeSays())
            onNode(hasTestTag(EDGE_SLIDER_TAG)).performTouchInput { up() }
            waitForIdle()
            assertTrue(!lensShown(), "the lens stayed after the finger let go")
            assertShown("2. Al-Baqara")
        }
    }
}
