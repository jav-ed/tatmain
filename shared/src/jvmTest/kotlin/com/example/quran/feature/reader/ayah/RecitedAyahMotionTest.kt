package com.example.quran.feature.reader.ayah

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.settings.ReaderLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The ayah being recited is marked by a wash that fades in and a bar that grows from the middle, and at once for a reader who asked for less motion. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class RecitedAyahMotionTest {
    private var recited by mutableStateOf(false)

    private fun SkikoComposeUiTest.show(reduceMotion: Boolean) {
        mainClock.autoAdvance = false
        setContent {
            QuranTheme(AppTheme.Light.colors, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                CompositionLocalProvider(LocalSystemReducesMotion provides reduceMotion) {
                    AyahRow(
                        ayah = 1, arabic = "", translations = emptyList(), layout = ReaderLayout.TranslationOnly,
                        highlighted = recited, playing = recited, saved = false, mark = null,
                        notes = emptyList(), onNotesClick = {}, sajdah = null, digits = NumberDigits.Western, onLongClick = {},
                    )
                }
            }
        }
        mainClock.advanceTimeByFrame()
    }

    // The rows where the bar is drawn: a pixel of the bar differs from one beside it inside the same wash, so the wash cancels out and only the bar counts.
    // Only the rows between the rounded corners of the wash are looked at, where its start edge is straight: there the two pixels differ only by the bar,
    // which stops short of the corners (AyahRow). The wash is found at the middle of the row, against the paper outside it.
    private fun SkikoComposeUiTest.barRows(): List<Int> {
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        val washRows = (0 until bitmap.height).filter { y -> bitmap.getColor(200, y) != bitmap.getColor(OUTSIDE_THE_WASH, y) }
        if (washRows.isEmpty()) return (0 until bitmap.height).filter { y -> bitmap.getColor(IN_THE_BAR, y) != bitmap.getColor(OUTSIDE_THE_WASH, y) }
        return (washRows.first() + WASH_CORNER..washRows.last() - WASH_CORNER).filter { y -> bitmap.getColor(IN_THE_BAR, y) != bitmap.getColor(BESIDE_THE_BAR, y) }
    }

    // How far the colour of one pixel is from its colour at rest, summed over the four channels.
    private fun SkikoComposeUiTest.distance(x: Int, y: Int, rest: Int): Int {
        val now = onRoot().captureToImage().asSkiaBitmap().getColor(x, y)
        return (0..3).sumOf { channel -> Math.abs(((now shr (channel * 8)) and 0xFF) - ((rest shr (channel * 8)) and 0xFF)) }
    }

    private fun SkikoComposeUiTest.frames(count: Int) = repeat(count) { mainClock.advanceTimeByFrame() }

    @Test
    fun theBarGrowsFromTheMiddleAndTheWashFadesIn() = runSkikoComposeUiTest(size = Size(400f, 300f), density = Density(1f)) {
        recited = false
        show(reduceMotion = false)
        assertEquals(0, barRows().size, "There is a bar before anything is recited")
        val restWash = onRoot().captureToImage().asSkiaBitmap().getColor(200, INSIDE_THE_WASH)

        recited = true
        frames(6)
        val growing = barRows()
        val growingWash = distance(200, INSIDE_THE_WASH, restWash)
        mainClock.advanceTimeBy(1_000)
        val full = barRows()
        val fullWash = distance(200, INSIDE_THE_WASH, restWash)

        assertTrue(growing.size in 1 until full.size, "The bar was not growing after 6 frames (${growing.size} of ${full.size} pixels)")
        // It grows from the middle: it begins away from the top and the bottom edge of the row, and stays centred.
        assertTrue(growing.first() > full.first() && growing.last() < full.last(), "The bar did not grow from the middle")
        assertTrue(growingWash in 1 until fullWash, "The wash was not fading in ($growingWash of $fullWash)")

        recited = false
        frames(6)
        assertTrue(barRows().size in 1 until full.size, "The bar did not shrink away gradually")
        mainClock.advanceTimeBy(1_000)
        assertEquals(0, barRows().size, "The bar did not go")
        assertEquals(0, distance(200, INSIDE_THE_WASH, restWash), "The wash did not go")
    }

    @Test
    fun withLessMotionTheMarkComesAndGoesAtOnce() = runSkikoComposeUiTest(size = Size(400f, 300f), density = Density(1f)) {
        recited = false
        show(reduceMotion = true)
        val restWash = onRoot().captureToImage().asSkiaBitmap().getColor(200, INSIDE_THE_WASH)

        recited = true
        frames(2)
        val atOnce = barRows()
        val atOnceWash = distance(200, INSIDE_THE_WASH, restWash)
        mainClock.advanceTimeBy(1_000)
        assertEquals(atOnce, barRows(), "The bar was still moving after two frames")
        assertEquals(atOnceWash, distance(200, INSIDE_THE_WASH, restWash), "The wash was still moving after two frames")
        assertTrue(atOnceWash > 0 && atOnce.isNotEmpty(), "The mark did not come at once")

        recited = false
        frames(2)
        assertEquals(0, barRows().size, "The bar did not go at once")
    }

    private companion object {
        // The wash and the bar begin WASH_INSET (6 dp, so 6 px at density 1) in from the start edge; the bar is 3 px wide. A pixel 1 px from the edge is paper,
        // one at 7 px is the bar, one at 14 px is the wash beside it.
        const val OUTSIDE_THE_WASH = 1
        const val IN_THE_BAR = 7
        const val BESIDE_THE_BAR = 14
        // WASH_CORNER of AyahRow: the rows of the rounded corners, where the edge of the wash curves away from the bar.
        const val WASH_CORNER = 14
        // The wash starts WASH_AIR (4 dp, so 4 px at density 1) below the top of the row (AyahRow): a pixel 2 px from the top never changes colour, one at 8 px is inside the shape.
        const val INSIDE_THE_WASH = 8
    }
}
