package com.example.quran.comparison

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.settings.MAX_ARABIC_SIZE
import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.MIN_ARABIC_SIZE
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE
import java.io.File

@OptIn(ExperimentalTestApi::class)
fun main(args: Array<String>) {
    val directory = File(args.single())
    check(directory.isDirectory || directory.mkdirs()) { "Cannot create comparison directory $directory" }
    val sample = readingSample()
    val state = ComparisonState()
    runSkikoComposeUiTest(size = Size(1840f, 1270f), density = Density(2f)) {
        setContent { Comparison(state, toolbar = false, sample) }
        capture(directory, "sizes")
        val original = state.settings.arabicSize
        onAllNodesWithContentDescription("Larger")[0].performClick()
        runOnIdle { check(state.settings.arabicSize == original + 2f) { "Tatmain's size step did not update the preview" } }
        onNodeWithContentDescription("Decrease Arabic size").performClick()
        runOnIdle { check(state.settings.arabicSize == original) { "The trial step did not undo Tatmain's step" } }
        val ruler = onNodeWithTag("Translation size")
        val initial = state.settings.translationSize
        ruler.performSemanticsAction(SemanticsActions.RequestFocus)
        ruler.performKeyInput { pressKey(Key.DirectionRight) }
        runOnIdle { check(state.settings.translationSize == initial + 1f) { "Arrow key should move a single unit on the ruler" } }
        for ((label, range) in listOf("Arabic size" to MIN_ARABIC_SIZE..MAX_ARABIC_SIZE, "Translation size" to MIN_TRANSLATION_SIZE..MAX_TRANSLATION_SIZE)) {
            val control = onNodeWithTag(label)
            control.performSemanticsAction(SemanticsActions.SetProgress) { it(range.endInclusive) }
            onNodeWithContentDescription("Increase $label").assertIsNotEnabled()
            control.performSemanticsAction(SemanticsActions.SetProgress) { it(range.start) }
            onNodeWithContentDescription("Decrease $label").assertIsNotEnabled()
            control.performTouchInput {
                swipe(Offset(1f, centerY), Offset(width - 1f, centerY), durationMillis = 450)
            }
            onNodeWithContentDescription("Increase $label").assertIsNotEnabled()
            onNodeWithContentDescription("Decrease $label").assertIsEnabled()
            runOnIdle { state.reset() }
        }
        runOnIdle { state.reset() }
        onNodeWithTag("spacing-Roomy").performClick()
        runOnIdle { check(state.settings.lineSpacing == LineSpacing.Roomy) { "Roomy did not change the preview" } }
        println("Both sizes, drag gestures, range limits, spacing and one-unit keyboard adjustments passed.")
    }
    state.night = true
    state.settings = state.settings.copy(arabicSize = 38f, translationSize = 21f)
    runSkikoComposeUiTest(size = Size(1840f, 1334f), density = Density(2f)) {
        setContent { Comparison(state, toolbar = false, sample) }
        capture(directory, "sizes-night")
    }
    state.still = true
    state.reset()
    runSkikoComposeUiTest(size = Size(375f, 1860f), density = Density(1f, 1.5f)) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Comparison(state, toolbar = true, sample)
            }
        }
        capture(directory, "sizes-large-rtl")
        onNodeWithTag("spacing-Tight").performScrollTo().performClick()
        onNodeWithText("Reset").performScrollTo().performClick()
        runOnIdle { check(state.settings.lineSpacing == LineSpacing.Normal) { "Reset did not restore normal line spacing" } }
    }
}
