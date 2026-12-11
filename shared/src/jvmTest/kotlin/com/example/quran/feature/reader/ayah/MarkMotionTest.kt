package com.example.quran.feature.reader.ayah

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
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.StarBadge
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.settings.ReaderLayout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the reader does to an ayah, marking it with a colour or saving it, answers with a soft change and not a switch. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class MarkMotionTest {
    private var mark by mutableStateOf<HighlightColor?>(null)
    private var saved by mutableStateOf(false)

    private fun SkikoComposeUiTest.theme(reduceMotion: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        mainClock.autoAdvance = false
        setContent {
            QuranTheme(AppTheme.Light.colors, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                CompositionLocalProvider(LocalSystemReducesMotion provides reduceMotion) { content() }
            }
        }
        mainClock.advanceTimeByFrame()
    }

    private fun SkikoComposeUiTest.frames(count: Int) = repeat(count) { mainClock.advanceTimeByFrame() }

    private fun SkikoComposeUiTest.row(reduceMotion: Boolean) = theme(reduceMotion) {
        AyahRow(
            ayah = 1, arabic = "", translations = emptyList(), layout = ReaderLayout.TranslationOnly,
            highlighted = false, playing = false, saved = false, mark = mark,
            notes = emptyList(), onNotesClick = {}, sajdah = null, digits = NumberDigits.Western, onLongClick = {},
        )
    }

    // The width of everything on the white that is not white: the star with its outline.
    private fun SkikoComposeUiTest.starWidth(): Int {
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        val white = 0xFFFFFFFF.toInt()
        val columns = (0 until bitmap.width).filter { x -> (0 until bitmap.height).any { y -> bitmap.getColor(x, y) != white } }
        return if (columns.isEmpty()) 0 else columns.last() - columns.first() + 1
    }

    // How far the colour of one pixel is from the given one, summed over the four channels.
    private fun SkikoComposeUiTest.distance(rest: Int): Int {
        val now = onRoot().captureToImage().asSkiaBitmap().getColor(200, INSIDE_THE_WASH)
        return (0..3).sumOf { channel -> Math.abs(((now shr (channel * 8)) and 0xFF) - ((rest shr (channel * 8)) and 0xFF)) }
    }

    @Test
    fun aColourMarkFadesInAndOut() = runSkikoComposeUiTest(size = Size(400f, 300f), density = Density(1f)) {
        mark = null
        row(reduceMotion = false)
        val rest = onRoot().captureToImage().asSkiaBitmap().getColor(200, INSIDE_THE_WASH)

        mark = HighlightColor.Gold
        frames(4)
        val fading = distance(rest)
        mainClock.advanceTimeBy(1_000)
        val full = distance(rest)
        assertTrue(fading in 1 until full, "The colour did not fade in ($fading of $full)")

        mark = null
        frames(4)
        assertTrue(distance(rest) in 1 until full, "The colour did not fade out")
        mainClock.advanceTimeBy(1_000)
        assertEquals(0, distance(rest), "The colour did not go")
    }

    @Test
    fun aColourMarkIsThereAtOnceWithLessMotion() = runSkikoComposeUiTest(size = Size(400f, 300f), density = Density(1f)) {
        mark = null
        row(reduceMotion = true)
        val rest = onRoot().captureToImage().asSkiaBitmap().getColor(200, INSIDE_THE_WASH)

        mark = HighlightColor.Gold
        frames(2)
        val atOnce = distance(rest)
        mainClock.advanceTimeBy(1_000)
        assertTrue(atOnce > 0, "The colour did not come at once")
        assertEquals(atOnce, distance(rest), "The colour was still moving after two frames")
    }

    private fun SkikoComposeUiTest.star(reduceMotion: Boolean, filledFromTheStart: Boolean) {
        saved = filledFromTheStart
        theme(reduceMotion) {
            Box(Modifier.size(100.dp).background(Color.White), contentAlignment = Alignment.Center) {
                StarBadge(number = "7", size = 60.dp, textStyle = QuranTheme.typography.caption, fill = if (saved) Color(0x66C9A227) else Color.Unspecified)
            }
        }
    }

    @Test
    fun aStarThatIsSavedSettlesIntoItsPlace() = runSkikoComposeUiTest(size = Size(100f, 100f), density = Density(1f)) {
        star(reduceMotion = false, filledFromTheStart = false)
        val rest = starWidth()
        assertTrue(rest > 0)

        saved = true
        frames(2)
        val settling = starWidth()
        mainClock.advanceTimeBy(1_000)
        assertTrue(settling < rest, "The star did not start smaller ($settling of $rest)")
        assertEquals(rest, starWidth(), "The star did not settle back to its size")
    }

    @Test
    fun aStarThatIsAlreadySavedWhenItComesIntoViewDoesNotMove() = runSkikoComposeUiTest(size = Size(100f, 100f), density = Density(1f)) {
        star(reduceMotion = false, filledFromTheStart = true)
        val first = starWidth()
        mainClock.advanceTimeBy(1_000)
        assertEquals(first, starWidth())
    }

    @Test
    fun withLessMotionTheStarDoesNotSettle() = runSkikoComposeUiTest(size = Size(100f, 100f), density = Density(1f)) {
        star(reduceMotion = true, filledFromTheStart = false)
        val rest = starWidth()
        saved = true
        frames(2)
        assertEquals(rest, starWidth())
    }
}

// The wash of an ayah starts WASH_AIR (4 dp, so 4 px at density 1) below the top of the row (AyahRow): a pixel 2 px from the top never changes colour, one at 8 px is inside the shape.
private const val INSIDE_THE_WASH = 8
