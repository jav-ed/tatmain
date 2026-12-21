package com.example.quran.core.design.components.sheets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.testing.UiTests
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A sheet follows the finger: it goes down with it, goes back when let go early, and is dismissed when pulled far enough, also by pulling its own content down. A sheet with a place behind it (the
 * player's full reader) also rises with the finger and opens that place when pulled up far enough.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(UiTests::class)
class SheetPullTest {
    private var dismissed = 0
    private var opened = 0

    // A window of 800 pixels with a sheet 300 pixels high at its bottom, so it rests with its top at 500.
    private fun SkikoComposeUiTest.show(reduceMotion: Boolean = false, liftable: Boolean = false, content: @Composable () -> Unit) {
        dismissed = 0
        opened = 0
        mainClock.autoAdvance = false
        setContent {
            QuranTheme(AppTheme.Light, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                CompositionLocalProvider(LocalSystemReducesMotion provides reduceMotion) {
                    Box(Modifier.fillMaxSize()) { SheetHost(visible = true, onDismiss = { dismissed++ }, onPullUp = if (liftable) "Open" to { opened++ } else null, content = content) }
                }
            }
        }
        // The slide in is over before anything is pulled.
        mainClock.advanceTimeBy(1_000)
    }

    private fun SkikoComposeUiTest.top() = onNodeWithTag(SHEET).getBoundsInRoot().top.value

    // A slow pull of [distance] pixels over a second, held there at the end for the check.
    private fun SkikoComposeUiTest.pull(distance: Float, release: Boolean) {
        onNodeWithTag(SHEET).performTouchInput {
            down(Offset(center.x, 50f))
            moveBy(Offset(0f, distance), delayMillis = 1_000)
            if (release) up()
        }
        mainClock.advanceTimeByFrame()
    }

    private val plainSheet: @Composable () -> Unit = { Box(Modifier.size(400.dp, 300.dp).testTag(SHEET)) }

    @Test
    fun theSheetFollowsTheFingerAndGoesBackWhenLetGoEarly() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(content = plainSheet)
        assertEquals(500f, top())

        pull(distance = 60f, release = false)
        assertTrue(top() > 500f, "The sheet did not follow the finger (top at ${top()})")

        onNodeWithTag(SHEET).performTouchInput { up() }
        mainClock.advanceTimeBy(1_000)
        assertEquals(500f, top(), "The sheet did not go back")
        assertEquals(0, dismissed)
    }

    @Test
    fun aSheetPulledFarEnoughIsDismissed() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(content = plainSheet)
        pull(distance = 200f, release = true)
        mainClock.advanceTimeBy(300)
        assertEquals(1, dismissed)
    }

    @Test
    fun aSheetIsNeverPushedUp() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(content = plainSheet)
        pull(distance = -120f, release = true)
        mainClock.advanceTimeBy(500)
        assertEquals(500f, top())
        assertEquals(0, dismissed)
    }

    @Test
    fun aSheetWithAPlaceBehindItRisesAndOpensItWhenPulledUpFarEnough() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(liftable = true, content = plainSheet)
        // Past the 96 dp that open it, slowly, so it is the distance and not a flick that opens.
        pull(distance = -160f, release = false)
        assertTrue(top() < 500f, "The sheet did not rise with the finger (top at ${top()})")
        onNodeWithTag(SHEET).performTouchInput { up() }
        mainClock.advanceTimeBy(300)
        assertEquals(1, opened)
        assertEquals(0, dismissed)
    }

    @Test
    fun aShortPullUpSinksBackAndOpensNothing() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(liftable = true, content = plainSheet)
        pull(distance = -50f, release = true)
        mainClock.advanceTimeBy(1_000)
        assertEquals(500f, top(), "The sheet did not sink back")
        assertEquals(0, opened)
    }

    private val scrollingSheet: @Composable () -> Unit = {
        Column(Modifier.size(400.dp, 300.dp).verticalScroll(rememberScrollState()).testTag(SHEET)) { repeat(10) { Box(Modifier.size(400.dp, 100.dp)) } }
    }

    @Test
    fun aScrollingSheetPulledDownAtItsTopFollowsTheFinger() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(content = scrollingSheet)
        pull(distance = 60f, release = false)
        assertTrue(top() > 500f, "Pulling the content down did not pull the sheet (top at ${top()})")
        onNodeWithTag(SHEET).performTouchInput { up() }
        mainClock.advanceTimeBy(1_000)
        assertEquals(500f, top())
    }

    @Test
    fun aScrollingSheetScrollsItsContentFirst() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(content = scrollingSheet)
        // Up first: the content moves up under the finger and the sheet stays where it is.
        pull(distance = -120f, release = true)
        mainClock.advanceTimeBy(500)
        assertEquals(500f, top(), "The sheet moved while its content could scroll")
        assertEquals(0, dismissed)
    }

    @Test
    fun withLessMotionTheSheetIsBackAtOnceButStillFollowsTheFinger() = runSkikoComposeUiTest(size = Size(400f, 800f), density = Density(1f)) {
        show(reduceMotion = true, content = plainSheet)
        pull(distance = 60f, release = false)
        assertTrue(top() > 500f, "The sheet did not follow the finger")
        onNodeWithTag(SHEET).performTouchInput { up() }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertEquals(500f, top(), "The sheet was not back at once")
    }

    private companion object {
        const val SHEET = "sheet"
    }
}
