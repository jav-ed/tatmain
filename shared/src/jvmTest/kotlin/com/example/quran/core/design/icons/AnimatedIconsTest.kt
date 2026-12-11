package com.example.quran.core.design.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.components.PlayPauseIcon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The two icons that move: the check mark that draws itself and the play and pause symbols that turn into each other. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class AnimatedIconsTest {
    private fun SkikoComposeUiTest.darkPixels(): Int {
        val bitmap: ImageBitmap = onRoot().captureToImage()
        val pixels = bitmap.asSkiaBitmap()
        return (0 until pixels.height).sumOf { y -> (0 until pixels.width).count { x -> (pixels.getColor(x, y) and 0xFF) < 128 } }
    }

    private fun SkikoComposeUiTest.show(reduced: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) = setContent {
        CompositionLocalProvider(LocalSystemReducesMotion provides reduced) {
            Box(Modifier.size(64.dp).background(Color.White), contentAlignment = Alignment.Center) { content() }
        }
    }

    // How many dark pixels an icon has once drawn completely, measured with the plain icon.
    private fun staticPixels(icon: ImageVector): Int {
        var pixels = 0
        runSkikoComposeUiTest(size = Size(64f, 64f), density = Density(1f)) {
            show(reduced = false) { LucideIcon(icon, Color.Black, size = 48.dp) }
            pixels = darkPixels()
        }
        return pixels
    }

    @Test
    fun theCheckMarkDrawsItselfAndEndsAsTheWholeIcon() = runSkikoComposeUiTest(size = Size(64f, 64f), density = Density(1f)) {
        val whole = staticPixels(LucideIcons.Check)
        mainClock.autoAdvance = false
        show(reduced = false) { DrawOnIcon(LucideIcons.Check, Color.Black, size = 48.dp) }

        mainClock.advanceTimeBy(16)
        val start = darkPixels()
        mainClock.advanceTimeBy(150)
        val middle = darkPixels()
        mainClock.advanceTimeBy(1000)
        val end = darkPixels()

        assertTrue(start < whole / 3, "The check mark was drawn at once ($start of $whole dark pixels at the start)")
        assertTrue(middle in (start + 1) until end, "The check mark did not grow ($start, $middle, $end)")
        assertEquals(whole, end, "The finished check mark is not the whole icon")
    }

    @Test
    fun withLessMotionTheCheckMarkIsThereAtOnce() = runSkikoComposeUiTest(size = Size(64f, 64f), density = Density(1f)) {
        val whole = staticPixels(LucideIcons.Check)
        mainClock.autoAdvance = false
        show(reduced = true) { DrawOnIcon(LucideIcons.Check, Color.Black, size = 48.dp) }

        mainClock.advanceTimeBy(16)

        assertEquals(whole, darkPixels())
    }

    @Test
    fun thePlaySymbolTurnsIntoThePauseSymbol() = runSkikoComposeUiTest(size = Size(64f, 64f), density = Density(1f)) {
        val play = staticPixels(LucideIcons.PlayFilled)
        val pause = staticPixels(LucideIcons.PauseFilled)
        var playing by mutableStateOf(false)
        mainClock.autoAdvance = false
        show(reduced = false) { PlayPauseIcon(playing, Color.Black, size = 48.dp) }
        mainClock.advanceTimeBy(500)
        assertEquals(play, darkPixels(), "Not the play symbol while paused")

        playing = true
        mainClock.advanceTimeBy(500)

        assertEquals(pause, darkPixels(), "Not the pause symbol while playing")
    }
}
