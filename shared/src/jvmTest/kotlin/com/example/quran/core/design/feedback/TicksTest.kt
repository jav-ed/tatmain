package com.example.quran.core.design.feedback

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.core.design.components.controls.RemoveWithConfirm
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import kotlin.test.Test
import kotlin.test.assertEquals

/** The light ticks: each moment gives its own, and none is given when the reader switched them off. */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class TicksTest {
    private fun ticksWith(wanted: Boolean): Pair<Ticks, RecordingHaptics> {
        val haptics = RecordingHaptics()
        return Ticks(haptics.onlyWhen(wanted)) to haptics
    }

    @Test
    fun eachMomentGivesItsOwnTick() {
        val (ticks, haptics) = ticksWith(wanted = true)
        ticks.saved()
        ticks.unsaved()
        ticks.removed()
        ticks.done()
        assertEquals(listOf(HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff, HapticFeedbackType.Confirm, HapticFeedbackType.Confirm), haptics.given)
    }

    @Test
    fun nothingIsGivenWhenTheReaderSwitchedThemOff() {
        val (ticks, haptics) = ticksWith(wanted = false)
        ticks.saved()
        ticks.unsaved()
        ticks.removed()
        ticks.done()
        assertEquals(emptyList(), haptics.given)
    }

    private fun androidx.compose.ui.test.SkikoComposeUiTest.showRemove(haptics: RecordingHaptics, onConfirm: () -> Unit) = setContent {
        QuranTheme(AppTheme.Light.colors, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) { RemoveWithConfirm("Delete this thing", "Delete it?", onConfirm) }
        }
    }

    @Test
    fun takingSomethingAwayGivesATickOnlyAfterTheQuestionWasAnsweredYes() = runSkikoComposeUiTest {
        val haptics = RecordingHaptics()
        var removed = 0
        showRemove(haptics) { removed++ }

        onNodeWithContentDescription("Delete this thing").performClick()
        onNodeWithText("Keep").performClick()
        assertEquals(emptyList(), haptics.given, "asking, or keeping it, must not vibrate")

        onNodeWithContentDescription("Delete this thing").performClick()
        onNodeWithText("Delete").performClick()
        assertEquals(listOf(HapticFeedbackType.Confirm), haptics.given)
        assertEquals(1, removed)
    }

    private fun androidx.compose.ui.test.SkikoComposeUiTest.onNodeWithContentDescription(text: String) = onNode(androidx.compose.ui.test.hasContentDescription(text))
}
