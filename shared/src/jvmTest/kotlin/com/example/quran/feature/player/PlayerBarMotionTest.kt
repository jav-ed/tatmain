package com.example.quran.feature.player

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The player bar arrives and leaves at the pace of the app's motion, and at once for a reader who asked for less motion. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class PlayerBarMotionTest {
    private val player = PlaybackController(FakeAudioEngine(), FakeAudioLibrary(surahs = setOf(1)))
    private val playing = PlayerState.Playing(Reciters.all.first(), AyahRef(1, 2), ayahCount = 7, isPlaying = true)

    private var state by mutableStateOf<PlayerState>(PlayerState.Idle)

    private fun SkikoComposeUiTest.show(reduceMotion: Boolean) {
        mainClock.autoAdvance = false
        setContent {
            QuranTheme(AppTheme.Light, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                CompositionLocalProvider(LocalSystemReducesMotion provides reduceMotion) {
                    Box(Modifier.testTag(HOST)) { PlayerBarHost(state, { "Surah $it" }, {}, player, onOpen = {}, onOpenReader = null) }
                }
            }
        }
        mainClock.advanceTimeByFrame()
    }

    private fun SkikoComposeUiTest.hostHeight(): Float = onNodeWithTag(HOST).getBoundsInRoot().let { (it.bottom - it.top).value }

    @Test
    fun theBarSlidesInAtTheAppsPaceAndOutAgain() = runSkikoComposeUiTest(size = Size(800f, 1200f), density = Density(1f)) {
        state = PlayerState.Idle
        show(reduceMotion = false)
        assertEquals(0f, hostHeight(), "An idle player must take no room")

        state = playing
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        val arriving = hostHeight()
        mainClock.advanceTimeBy(1_000)
        val arrived = hostHeight()
        assertTrue(arrived > 0f, "The bar never arrived")
        assertTrue(arriving < arrived, "The bar was at its full size after two frames ($arriving of $arrived): it did not slide")

        state = PlayerState.Idle
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertTrue(hostHeight() > 0f, "The bar disappeared at once instead of sliding out")
        mainClock.advanceTimeBy(1_000)
        assertEquals(0f, hostHeight(), "The bar did not leave")
    }

    @Test
    fun withLessMotionTheBarComesAndGoesAtOnce() = runSkikoComposeUiTest(size = Size(800f, 1200f), density = Density(1f)) {
        state = PlayerState.Idle
        show(reduceMotion = true)

        state = playing
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        val arriving = hostHeight()
        mainClock.advanceTimeBy(1_000)
        assertTrue(arriving > 0f, "The bar did not come at once")
        assertEquals(hostHeight(), arriving, "The bar was still moving after two frames")

        state = PlayerState.Idle
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertEquals(0f, hostHeight(), "The bar did not leave at once")
    }

    private companion object {
        const val HOST = "playerBarHost"
    }
}
