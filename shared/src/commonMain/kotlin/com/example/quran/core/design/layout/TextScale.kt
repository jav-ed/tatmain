package com.example.quran.core.design.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType

/**
 * What the app does at the larger text sizes of the system (DESIGN.md: a reader who made all text large still reads every page). Two sizes are told apart: [isLargeText]
 * from 1.3, where a row stacks what stood side by side (the Arabic name goes under the Latin one and never leaves, a count goes under the name) so the name keeps its
 * room, and the glue that keeps a name whole ([com.example.quran.core.design.components.text.NameText]) is let go, because a glued piece wider than the line would break in the middle of a word.
 * Text from [BIG_TEXT_FROM_SP] up (titles, figures, names) grows at most [BIG_TEXT_MAX_SCALE] times however large the system text is: in the spirit of the
 * non-linear font scaling of Android 14 (a plain rule of ours, not its table), so a title of 28 sp is 36 dp at twice the size and not 56, and what a reader reads (the translation, the captions) grows in full.
 */
@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE

/** Keeps the text size of [content] at most [max] times the default, for a drawing that holds text (a number in a ring) and cannot grow with it. */
@Composable
fun AtMostTextScale(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= max) content() else CompositionLocalProvider(LocalDensity provides Density(density.density, max)) { content() }
}

/** [style] as it is drawn at [fontScale]: a size of [BIG_TEXT_FROM_SP] or more is brought back so that it grows at most [BIG_TEXT_MAX_SCALE] times. */
fun TextStyle.forTextScale(fontScale: Float): TextStyle {
    if (fontScale <= BIG_TEXT_MAX_SCALE || fontSize.type != TextUnitType.Sp || fontSize.value < BIG_TEXT_FROM_SP) return this
    val back = BIG_TEXT_MAX_SCALE / fontScale
    return copy(fontSize = fontSize * back.toDouble(), lineHeight = lineHeight.scaledBy(back), letterSpacing = letterSpacing.scaledBy(back))
}

private fun TextUnit.scaledBy(factor: Float): TextUnit = if (type == TextUnitType.Sp) this * factor.toDouble() else this

private const val LARGE_TEXT_SCALE = 1.3f
private const val BIG_TEXT_FROM_SP = 24f
private const val BIG_TEXT_MAX_SCALE = 1.3f
