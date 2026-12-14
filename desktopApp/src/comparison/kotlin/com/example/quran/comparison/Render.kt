package com.example.quran.comparison

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.contrastRatio
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

/** Render actual components, including the comparison endpoints, without a desktop window or personal data. */
@OptIn(ExperimentalTestApi::class)
fun main(args: Array<String>) {
    val directory = File(args.single())
    check(directory.isDirectory || directory.mkdirs()) { "Cannot create comparison directory $directory" }
    val state = ComparisonState()
    for (theme in AppTheme.entries) {
        val c = theme.colors
        val group = c.highlight.compositeOver(c.background)
        val ratios = mapOf(
            "tab label" to contrastRatio(c.onHighlightSecondary.compositeOver(group), group),
            "raised tab label" to c.highlight.compositeOver(c.surface).let { contrastRatio(c.onHighlightSecondary.compositeOver(it), it) },
            "selection" to contrastRatio(c.ornamentText, c.surface),
            "button" to contrastRatio(c.onFoot, c.foot),
            "switch" to contrastRatio(c.accent, c.onAccent),
            "thumb" to contrastRatio(c.ornament, c.background),
        )
        println("$theme contrast $ratios")
        for ((role, ratio) in ratios) {
            check(ratio >= if (role == "thumb") 3.0 else 4.5) { "$theme $role has insufficient contrast at $ratio" }
        }
    }
    runSkikoComposeUiTest(size = Size(1840f, 1256f), density = Density(2f)) {
        setContent { Comparison(state, toolbar = false) }
        capture(directory, "custom")
        runOnIdle { state.custom = false }
        capture(directory, "matched")
        runOnIdle {
            state.custom = true
            state.night = true
            state.goal = Goal(Period.Evening, 35, false)
        }
        capture(directory, "night")
        runOnIdle { state.reset() }
        onAllNodesWithText("Afternoon")[1].performClick()
        runOnIdle { check(state.goal.period == Period.Afternoon) { "Tab did not select Afternoon" } }
        onAllNodesWithText("Afternoon")[1].performSemanticsAction(SemanticsActions.RequestFocus)
        onAllNodesWithText("Afternoon")[1].performKeyInput { pressKey(Key.DirectionRight) }
        runOnIdle { check(state.goal.period == Period.Evening) { "Arrow key did not select Evening" } }
        onAllNodesWithText("Morning")[0].performClick()
        runOnIdle { check(state.goal.period == Period.Morning) { "Tatmain tab did not restore Morning" } }
        for (side in listOf("current", "prototype")) {
            runOnIdle { state.reset() }
            onNodeWithTag("$side-slider").performTouchInput { click(Offset(width * 0.75f, centerY)) }
            runOnIdle { check(state.goal.minutes in 45..48) { "$side slider gave ${state.goal.minutes} at three quarters" } }
            onNodeWithTag("$side-switch").performClick()
            runOnIdle { check(!state.goal.reminder) { "$side switch stayed on" } }
            onNodeWithTag("$side-save").performClick()
            runOnIdle { check(state.saved == state.goal) { "$side action failed to save the example" } }
            onNodeWithTag("current-save").assertIsNotEnabled()
            onNodeWithTag("prototype-save").assertIsNotEnabled()
        }
        runOnIdle { state.reset() }
        val slider = onNodeWithTag("prototype-slider")
        slider.performSemanticsAction(SemanticsActions.RequestFocus)
        slider.performKeyInput { pressKey(Key.DirectionRight) }
        runOnIdle { check(state.goal.minutes == 21) { "Expected 21 after Right, got ${state.goal.minutes}" } }
        println("Both control sets updated the shared example. Unstyled tab and slider keyboard navigation passed.")
    }

    // Exercise the stacked layout, larger type and mirrored controls on a narrow window.
    state.reset()
    state.still = true
    runSkikoComposeUiTest(size = Size(750f, 1334f), density = Density(2f, fontScale = 1.5f)) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Comparison(state, toolbar = true)
            }
        }
        onNodeWithText("Matched").performClick()
        runOnIdle { check(!state.custom) { "Matched styling was not applied" } }
        onNodeWithText("Custom").performClick()
        runOnIdle { check(state.custom) { "Custom styling was not applied" } }
        onNodeWithTag("prototype-switch").performScrollTo().performClick()
        runOnIdle { check(!state.goal.reminder) { "Mirrored switch did not change" } }
        onNodeWithTag("prototype-save").performScrollTo().performClick()
        runOnIdle { check(state.saved == state.goal) { "Mirrored save failed" } }
        println("Narrow mirrored window with large text and reduced motion passed.")
    }
    state.reset()
    state.night = false
    runSkikoComposeUiTest(size = Size(375f, 1680f), density = Density(1f, fontScale = 1.5f)) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Comparison(state, toolbar = true)
            }
        }
        capture(directory, "large-rtl")
    }
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.capture(directory: File, name: String) {
    waitForIdle()
    val bitmap = onRoot().captureToImage().asSkiaBitmap()
    Image.makeFromBitmap(bitmap).use { image ->
        val data = checkNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "Could not encode $name" }
        data.use { File(directory, "$name.png").writeBytes(it.bytes) }
    }
    println("Rendered $name")
}
