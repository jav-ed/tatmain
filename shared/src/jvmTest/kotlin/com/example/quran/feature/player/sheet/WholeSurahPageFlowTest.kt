package com.example.quran.feature.player.sheet

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import com.example.quran.core.design.components.controls.seek.bar.AYAH_SLIDER_DESCRIPTION
import kotlin.test.assertEquals
import com.example.quran.core.design.components.controls.seek.edge.EDGE_SLIDER_TAG
import androidx.compose.ui.test.hasTestTag
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The face of the player sheet for a recording that plays the surah whole and cannot say which ayah it is at (Raad Al-Kurdi, surah 100): it says why in plain words and is no dead end, the controls have the pause
 * alone, and the two ways on lead to the reciters and to the reader.
 */
@OptIn(ExperimentalTestApi::class)
class WholeSurahPageFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(100)))

    private fun runWhole(flow: SkikoComposeUiTest.() -> Unit) {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(reciterId = Reciters.RaadAlKurdi.id)) }
        runApp(store, ready = "Listen to this surah", startRoutes = parseStartRoute("reader:100:1"), player = player, flow = flow)
    }

    // The bar says "whole surah" where a recitation with marks says its ayah; a touch on its words opens the sheet.
    private fun SkikoComposeUiTest.openThePlayer() {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Whole surah · ", substring = true)
        onNode(hasText("Whole surah · ", substring = true)).performClick()
        assertShown("No ayah is shown for this recording")
    }

    @Test
    fun withoutADurationThePlayerKeepsThePauseAndOffersNoTimeBar() = runWhole {
        openThePlayer()

        assertShown("Whole surah")
        assertNotDescribed("Move through the recording")
        assertShown("Show in the reader")
        assertShown("Choose another reciter")
        // No ayah to step to, no ayah to go to: nothing that stays dimmed for as long as it plays.
        assertNotDescribed("Previous ayah")
        assertNotDescribed("Next ayah")
        // The one slider left on screen is the reader's own on its edge, behind the sheet: the sheet has none.
        assertEquals(1, onAllNodes(hasContentDescription(AYAH_SLIDER_DESCRIPTION)).fetchSemanticsNodes().size)
        assertEquals(1, onAllNodes(hasContentDescription(AYAH_SLIDER_DESCRIPTION) and hasTestTag(EDGE_SLIDER_TAG)).fetchSemanticsNodes().size)
        // The bar and the sheet each have a pause button; the sheet's comes last.
        onAllNodes(hasContentDescription("Pause")).onLast().performClick()
        assertTrue(engine.paused)
        assertDescribed("Play")
    }

    @Test
    fun aKnownDurationOffersTimeInsteadOfAyahStepsAndKeepsAPause() = runWhole {
        engine.duration = 3_720_000L
        openThePlayer()
        assertShown("1:02:00")
        onAllNodes(hasContentDescription("Pause")).onLast().performClick()
        onNode(hasContentDescription("Forward 10 seconds")).performClick()
        assertEquals(10_000L, engine.position)
        assertTrue(engine.paused)
        assertNotDescribed("Next ayah")
    }

    @Test
    fun theWayToTheRecitersLeadsToAVoiceThatCanBeFollowed() = runWhole {
        openThePlayer()

        onNodeWithText("Choose another reciter").performClick()

        // The sheet closes and the page of the reciters opens, with a voice recorded ayah by ayah in its list.
        assertShown("Mahmoud Khalil Al-Husary")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("No ayah is shown for this recording").isEmpty() }
    }

    @Test
    fun theWayToTheReaderClosesTheSheet() = runWhole {
        openThePlayer()

        onNodeWithText("Show in the reader").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("No ayah is shown for this recording").isEmpty() }
        // The reader is in view again: its bar has the view switch.
        assertDescribed("Change how the Quran is shown")
    }
}
