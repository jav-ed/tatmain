package com.example.quran.core.design.marks.emblems

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.marks.MarkCanvas
import com.example.quran.core.design.marks.MarkMedallion
import com.example.quran.core.design.marks.MarkOnGlass
import com.example.quran.core.design.theme.QuranTheme

/**
 * An emblem on its own, a square [side] wide, drawn in [ornament] (the accent of the theme, like the icons of the menu) mixed into what is [behind] it. [drawOn] makes it draw itself on when it first appears.
 * It is a picture and says nothing to a screen reader: the name of the topic beside it does. [wakeAfterDrawOn] and [wake] are for an emblem that wakes, see [MarkCanvas].
 */
@Composable
fun EmblemMark(
    kind: EmblemKind,
    side: Dp,
    behind: Color,
    modifier: Modifier = Modifier,
    ornament: Color = QuranTheme.colors.accent,
    drawOn: Boolean = false,
    wakeAfterDrawOn: Boolean = false,
    wake: Int = 0,
) {
    val mark = remember(kind) { emblemMark(kind) }
    MarkCanvas(mark, side, behind, ornament, modifier, drawOn, wakeAfterDrawOn, wake)
}

/** An emblem in gold on the dark glass of the theme, for the stage of a page ([com.example.quran.core.design.components.cards.stage.stage]). See [MarkOnGlass]. */
@Composable
fun EmblemOnGlass(kind: EmblemKind, side: Dp, modifier: Modifier = Modifier, drawOn: Boolean = false, wakeAfterDrawOn: Boolean = false, wake: Int = 0) =
    MarkOnGlass(remember(kind) { emblemMark(kind) }, side, modifier, drawOn, wakeAfterDrawOn, wake)

/** An emblem in its circle, [size] wide, see [MarkMedallion]: a topic looks the same wherever it is met. */
@Composable
fun EmblemMedallion(kind: EmblemKind, size: Dp, modifier: Modifier = Modifier, drawOn: Boolean = false, wakeAfterDrawOn: Boolean = false, wake: Int = 0) =
    MarkMedallion(remember(kind) { emblemMark(kind) }, size, modifier, drawOn, wakeAfterDrawOn, wake)
