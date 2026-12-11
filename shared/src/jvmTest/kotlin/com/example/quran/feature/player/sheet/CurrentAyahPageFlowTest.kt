package com.example.quran.feature.player.sheet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.design.components.controls.seek.bar.AYAH_SLIDER_DESCRIPTION
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * The first page of the player sheet: the ayah that is recited with the one before it and the one after it. The words they hold are the reader's business and are never asserted here: each of the three announces
 * its role, and the checks count them by that.
 */
@OptIn(ExperimentalTestApi::class)
class CurrentAyahPageFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    // Al-Faatiha has seven ayat, so both ends of a surah are a few touches away.
    private fun runReader(flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1"), player = player, flow = flow)

    private fun SkikoComposeUiTest.openThePlayer() {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 1 of 7 · ", substring = true)
        onNodeWithText("Ayah 1 of 7 · ", substring = true).performClick()
        assertShown("Ayah 1 of 7")
    }

    // The sheet's slider is the last of two: while a surah is recited the reader under the sheet shows its own ayah slider too (2026-12-03).
    private fun SkikoComposeUiTest.slider() = onAllNodes(hasContentDescription(AYAH_SLIDER_DESCRIPTION)).onLast()

    // The sheet merges its content into one node for a screen reader, which keeps one state description of the three, so the roles are looked for in the tree before the merge.
    private fun SkikoComposeUiTest.inView(role: String) =
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, role), useUnmergedTree = true).fetchSemanticsNodes().size

    // The view fades over to the next ayah, and for a moment both are there: the check waits until the view has settled on what it should show.
    private fun SkikoComposeUiTest.assertView(before: Int, now: Int, after: Int) {
        runCatching { waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { inView(BEFORE) == before && inView(NOW) == now && inView(AFTER) == after } }
            .onFailure { fail("The view should hold $before before, $now now and $after after, it holds ${inView(BEFORE)}, ${inView(NOW)} and ${inView(AFTER)}") }
    }

    @Test
    fun theAyahThatIsRecitedStandsBetweenTheOneBeforeAndTheOneAfter() = runReader {
        openThePlayer()

        // The first ayah has none before it.
        assertView(before = 0, now = 1, after = 1)

        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
        assertShown("Ayah 4 of 7")
        assertView(before = 1, now = 1, after = 1)

        // The last ayah has none after it.
        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(7f) }
        assertShown("Ayah 7 of 7")
        assertView(before = 1, now = 1, after = 0)
    }

    @Test
    fun theViewShowsTheAyahUnderTheFingerBeforeTheRecitationMovesThere() = runReader {
        openThePlayer()
        assertView(before = 0, now = 1, after = 1)

        slider().performTouchInput {
            down(Offset(1f, centerY))
            moveTo(Offset(width - 1f, centerY))
        }

        // The finger is at the last ayah: the view holds it with the one before it, and the recitation is still at the first.
        assertView(before = 1, now = 1, after = 0)
        assertEquals(0, engine.index, "The recitation stays where it is while the finger moves")

        slider().performTouchInput { up() }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { engine.index == 6 }
        assertView(before = 1, now = 1, after = 0)
    }

    private companion object {
        const val BEFORE = "Before the ayah that is recited"
        const val NOW = "Reciting now"
        const val AFTER = "After the ayah that is recited"
    }
}
