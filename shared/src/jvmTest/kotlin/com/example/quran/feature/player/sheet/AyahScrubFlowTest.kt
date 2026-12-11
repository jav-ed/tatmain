package com.example.quran.feature.player.sheet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.design.components.controls.seek.bar.AYAH_SLIDER_DESCRIPTION
import com.example.quran.core.design.components.controls.seek.lens.SCRUB_LENS_TAG
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.feedback.RecordingHaptics
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The slider of the player over a long surah. Al-Baqarah has 286 ayat, a little over 1 dp each on the bar, so the finger steers by the ruler that rises over the bar (see ScrubGear): these checks follow
 * the finger as the owner described the need, from the first ayah to the tenth, and look only at numbers and at what the sheet says, never at the words of an ayah.
 */
@OptIn(ExperimentalTestApi::class)
class AyahScrubFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()

    // Surah 1 is here for the Bismillah file that comes before the first ayah of every other surah.
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))
    private val haptics = RecordingHaptics()

    // The ayah the recitation is at (the queue of the engine also holds the Bismillah, so its index is not the ayah).
    private fun recitedAyah() = (player.state.value as? PlayerState.Playing)?.ayah?.ayah

    private fun runReader(flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:1"), player = player, haptic = haptics, flow = flow)

    private fun SkikoComposeUiTest.openThePlayer() {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 1 of 286 · ", substring = true)
        onNodeWithText("Ayah 1 of 286 · ", substring = true).performClick()
        assertShown("Ayah 1 of 286")
    }

    // The sheet's slider is the last one with the name: the reader under the sheet has a slider of its own while its quick scroll is held.
    private fun SkikoComposeUiTest.slider() = onAllNodes(hasContentDescription(AYAH_SLIDER_DESCRIPTION)).onLast()

    // The lens has no words for a screen reader, so it is looked for in the tree before the merge.
    private fun SkikoComposeUiTest.lens() = onAllNodes(hasTestTag(SCRUB_LENS_TAG), useUnmergedTree = true).fetchSemanticsNodes()

    // The ticks of the ruler only: the platform gives others of its own (holding an ayah) which are not what these checks are about.
    private fun ruledTicks() = haptics.given.filter { it == HapticFeedbackType.SegmentTick || it == HapticFeedbackType.SegmentFrequentTick }

    @Test
    fun fromTheFirstAyahToTheTenthBySlidingUpAndAlongWithoutClosingTheSheet() = runReader {
        openThePlayer()
        assertEquals(0, lens().size, "the lens is only there while a finger is on the bar")

        slider().performTouchInput {
            // On the thumb of the first ayah, which keeps its place; up to the ruler, where one ayah is one tick of 14 dp; then nine ticks along.
            down(Offset(8.dp.toPx(), centerY))
            moveTo(Offset(8.dp.toPx(), centerY - ScrubGear.FULL_DP.dp.toPx()))
            moveBy(Offset(9 * ScrubGear.FINEST_DP_PER_STEP.dp.toPx(), 0f))
        }
        assertShown("Ayah 10 of 286")
        assertEquals(1, recitedAyah(), "The recitation stays where it is while the finger moves")
        assertEquals(1, lens().size)
        assertTrue(onAllNodes(hasText("of 286"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(), "the lens says how many ayat the surah has")
        // Going up changed the grain of the ruler and is no tick; the nine ayat along are one light tick for the move.
        assertEquals(listOf(HapticFeedbackType.SegmentFrequentTick), ruledTicks())

        slider().performTouchInput { up() }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { recitedAyah() == 10 }
        // A finger that went up from the bar did not pull the sheet closed.
        assertShown("Ayah 10 of 286")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { lens().isEmpty() }
    }

    // The ayah the sheet says is under the finger, read from its headline "Ayah 10 of 286": a wrong number then names itself in the failure, where a wait would only time out.
    private fun SkikoComposeUiTest.shownAyah(): Int? = onAllNodes(hasText(" of 286", substring = true)).fetchSemanticsNodes()
        .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
        .firstNotNullOfOrNull { Regex("""Ayah (\d+) of 286""").matchEntire(it.text)?.groupValues?.get(1)?.toInt() }

    @Test
    fun aFingerThatMovesInManySmallStepsLandsOnTheSameAyahAsOneBigMove() = runReader {
        openThePlayer()

        slider().performTouchInput {
            down(Offset(8.dp.toPx(), centerY))
            // A real finger sends many small moves and not one jump: up to the finest ruler, then nine ticks along.
            repeat(SMALL_STEPS) { moveBy(Offset(0f, -ScrubGear.FULL_DP.dp.toPx() / SMALL_STEPS)) }
            repeat(SMALL_STEPS) { moveBy(Offset(9 * ScrubGear.FINEST_DP_PER_STEP.dp.toPx() / SMALL_STEPS, 0f)) }
        }
        waitForIdle()
        assertEquals(10, shownAyah())

        slider().performTouchInput { up() }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { recitedAyah() == 10 }
    }

    @Test
    fun aSlideAlongTheBarIsFeltFirmAndATapIsNotFelt() = runReader {
        openThePlayer()

        // On the bar the ruler is read in tenths, and what is felt is what is seen: a firm tick.
        slider().performTouchInput {
            down(Offset(8.dp.toPx(), centerY))
            moveBy(Offset(60.dp.toPx(), 0f))
        }
        assertEquals(listOf(HapticFeedbackType.SegmentTick), ruledTicks())
        slider().performTouchInput { up() }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { (recitedAyah() ?: 1) > 1 }
        val reached = recitedAyah()

        slider().performTouchInput { click(Offset(width / 4f, centerY)) }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { recitedAyah() != reached }
        assertEquals(listOf(HapticFeedbackType.SegmentTick), ruledTicks(), "a tap goes to the ayah and is not a tick")
    }
}

// How many small moves one stretch of a finger is made of when it is not one jump.
private const val SMALL_STEPS = 20
