package com.example.quran.feature.welcome

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.design.signature.SIGNATURE_SECONDS
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.feature.welcome.signature.SignaturePlayback
import com.example.quran.feature.welcome.signature.SignatureScreen
import com.example.quran.feature.welcome.signature.rememberSignaturePlayback
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class SignaturePlaybackTest {
    @Test
    fun theClockWaitsForVisibilityPausesReplaysAndStopsAtSevenSeconds() = runSkikoComposeUiTest {
        mainClock.autoAdvance = false
        lateinit var player: SignaturePlayback
        var visible by mutableStateOf(false)
        setContent { player = rememberSignaturePlayback(WelcomeScene.Water, visible) }
        mainClock.advanceTimeBy(500)
        assertEquals(0f, player.seconds())
        runOnIdle { visible = true }
        mainClock.advanceTimeBy(400)
        val beforePause = player.seconds()
        assertTrue(beforePause in 0.1f..0.45f)
        runOnIdle { player.toggle() }
        mainClock.advanceTimeBy(64)
        val paused = player.seconds()
        mainClock.advanceTimeBy(400)
        assertEquals(paused, player.seconds())
        runOnIdle { player.toggle() }
        mainClock.advanceTimeBy(400)
        assertTrue(player.seconds() > paused)
        runOnIdle { player.replay() }
        mainClock.advanceTimeBy(80)
        assertTrue(player.seconds() < paused)
        mainClock.advanceTimeBy(7400)
        assertTrue(player.finished)
        assertEquals(SIGNATURE_SECONDS, player.seconds())
    }

    @Test
    fun replayRestartsAPausedSceneAndChoosingAnotherStartsIt() {
        val quran = runBlocking {
            val repo = QuranRepository(ReadingText.shared)
            val metadata = repo.loadMetadata()
            repo.loadQuran(metadata, repo.readingPack(metadata))
        }
        runSkikoComposeUiTest(size = Size(320f, 690f), density = Density(1f, 1.5f)) {
            mainClock.autoAdvance = false
            var scene by mutableStateOf(WelcomeScene.Water)
            setContent {
                QuranTheme(AppTheme.Ink, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                    SignatureScreen(scene, quran, { scene = it }, {})
                }
            }
            mainClock.advanceTimeBy(160)
            onNodeWithContentDescription("Pause animation").performClick()
            mainClock.advanceTimeBy(64)
            onNodeWithContentDescription("Resume animation").assertExists()
            onNodeWithContentDescription("Replay welcome").performClick()
            mainClock.advanceTimeBy(80)
            onNodeWithContentDescription("Pause animation").assertExists()
            onNodeWithText("First light").performClick()
            mainClock.advanceTimeBy(80)
            assertEquals(WelcomeScene.Dawn, scene)
            onNodeWithText("First light").assertIsSelected()
            onNodeWithContentDescription("Pause animation").assertExists()
        }
    }
}
