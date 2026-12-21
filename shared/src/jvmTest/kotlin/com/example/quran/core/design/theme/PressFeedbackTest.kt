package com.example.quran.core.design.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.typography.quranTypography
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What a tappable thing does under a finger (the app-wide [QuranIndication]): it shows the press and goes back to rest. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class PressFeedbackTest {
    private fun SkikoComposeUiTest.showButton(reduceMotion: Boolean, onClick: () -> Unit = {}) = setContent {
        QuranTheme(AppTheme.Light, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
            CompositionLocalProvider(LocalSystemReducesMotion provides reduceMotion) {
                Box(Modifier.size(120.dp).background(Color.White), contentAlignment = Alignment.Center) {
                    IconSymbolButton(LucideIcons.X, "Tap me", onClick)
                }
            }
        }
    }

    // A number that changes when any pixel changes.
    private fun SkikoComposeUiTest.picture(): Long {
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        var sum = 0L
        for (y in 0 until bitmap.height) for (x in 0 until bitmap.width) sum = sum * 31 + bitmap.getColor(x, y)
        return sum
    }

    // The size of the symbol, as the number of dark pixels: a wash of the ink colour is too light to count, a shrink is not.
    private fun SkikoComposeUiTest.symbolPixels(): Int {
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        return (0 until bitmap.height).sumOf { y -> (0 until bitmap.width).count { x -> (bitmap.getColor(x, y) and 0xFF) < 128 } }
    }

    private fun SkikoComposeUiTest.press() {
        onNodeWithContentDescription("Tap me").performTouchInput { down(center) }
        mainClock.advanceTimeBy(400)
    }

    private fun SkikoComposeUiTest.letGo() {
        onNodeWithContentDescription("Tap me").performTouchInput { up() }
        mainClock.advanceTimeBy(400)
    }

    @Test
    fun aPressedButtonShrinksAndGrowsBackWhenLetGo() = runSkikoComposeUiTest(size = Size(120f, 120f), density = Density(1f)) {
        showButton(reduceMotion = false)
        val rest = symbolPixels()

        press()
        val pressed = symbolPixels()
        assertTrue(pressed < rest, "The symbol did not shrink under the finger ($pressed of $rest dark pixels)")

        letGo()
        assertEquals(rest, symbolPixels(), "The symbol did not come back to its size")
    }

    @Test
    fun aPressedButtonShowsAWash() = runSkikoComposeUiTest(size = Size(120f, 120f), density = Density(1f)) {
        showButton(reduceMotion = false)
        val rest = picture()

        press()

        assertNotEquals(rest, picture(), "A pressed button looks like one at rest")
    }

    @Test
    fun withReducedMotionThePressShowsAsAWashAndDoesNotShrink() = runSkikoComposeUiTest(size = Size(120f, 120f), density = Density(1f)) {
        showButton(reduceMotion = true)
        val restPixels = symbolPixels()
        val rest = picture()

        press()

        assertNotEquals(rest, picture(), "A pressed button looks like one at rest")
        assertEquals(restPixels, symbolPixels(), "The symbol moved although less motion was asked for")
    }

    @Test
    fun theButtonStillAnswersATap() = runSkikoComposeUiTest(size = Size(120f, 120f), density = Density(1f)) {
        var taps = 0
        showButton(reduceMotion = false) { taps++ }

        onNodeWithContentDescription("Tap me").performClick()

        assertEquals(1, taps)
    }
}
