package com.example.quran.feature.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.design.components.controls.seek.lens.SCRUB_LENS_TAG
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The player bar slid through the ayat (owner, 2026-12-04): a finger sliding sideways on its words moves the recitation when it lets go, and a paused recitation stays paused. Numbers only, never the words of an ayah. */
@OptIn(ExperimentalTestApi::class)
class PlayerBarSlideFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()

    // Surah 1 is here for the Bismillah file that comes before the first ayah of every other surah.
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    private fun playing() = checkNotNull(player.state.value as? PlayerState.Playing) { "Nothing is recited; the player is ${player.state.value}" }

    private fun SkikoComposeUiTest.lensShown() = onAllNodes(hasTestTag(SCRUB_LENS_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    // The first tap on the portrait opens the reader. A second tap opens its menu without duplicating the reading view.
    @Test
    fun fromHomeTheBarOpensThePlayingPlaceThenTheControls() {
        player.playFrom(perAyahVoice, surah = 2, surahName = "Al-Baqara", ayah = 34, ayahCount = 286)
        player.pause()
        runApp(perAyahStore(), ready = "All features", startRoutes = parseStartRoute("home"), player = player) {
            val bar = onNodeWithText("Ayah 34 of 286 · ", substring = true)
            bar.performTouchInput { click(Offset(36f, centerY)) }
            assertShown("2. Al-Baqara")
            assertMissing("Options")
            onNode(hasTestTag("reader-ayah-2:34"), useUnmergedTree = true).assertExists()
            bar.performClick()
            assertShown("Go to")
            assertShown("Options")
            assertEquals(34, playing().ayah.ayah)
            assertTrue(engine.paused)
            systemBack()
            assertShown("2. Al-Baqara")
        }
    }

    @Test
    fun pullingUpFromThePlayButtonOpensControlsWithoutStartingAudio() {
        player.playFrom(perAyahVoice, surah = 2, surahName = "Al-Baqara", ayah = 34, ayahCount = 286)
        player.pause()
        runApp(perAyahStore(), ready = "All features", startRoutes = parseStartRoute("home"), player = player) {
            onNodeWithContentDescription("Play").performTouchInput { swipe(center, center - Offset(0f, 160f)) }
            assertShown("Go to")
            assertShown("Options")
            assertTrue(engine.paused)
            assertEquals(34, playing().ayah.ayah)
            systemBack()
            assertDescribed("All features")
        }
    }

    @Test
    fun aSlideOnTheBarMovesAPausedRecitationWhenTheFingerLetsGoAndKeepsItPaused() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:1"), player = player) {
        onNodeWithContentDescription("Listen to this surah").performClick()
        assertShown("Ayah 1 of 286 · ", substring = true)
        onNodeWithContentDescription("Pause").performClick()
        waitForIdle()
        assertEquals(false, playing().isPlaying)

        // Sideways over half of the words: across the whole of them is the whole surah, so half is far into it.
        onNodeWithText("Ayah 1 of 286 · ", substring = true).performTouchInput {
            down(Offset(width * 0.2f, centerY))
            moveBy(Offset(width * 0.25f, 0f))
            moveBy(Offset(width * 0.25f, 0f))
        }
        waitForIdle()
        assertTrue(lensShown(), "the lens of the slider did not rise while the finger slid")
        assertEquals(1, playing().ayah.ayah, "the recitation moved before the finger let go")

        onNodeWithText("Ayah 1 of 286 · ", substring = true).performTouchInput { up() }
        waitForIdle()
        val ayah = playing().ayah.ayah
        assertTrue(ayah in 100..200, "half of the bar should be about the middle of 286 ayat, the recitation is at $ayah")
        assertEquals(false, playing().isPlaying, "the slide started a paused recitation")
        assertShown("Ayah $ayah of 286 · ", substring = true)
    }
}
