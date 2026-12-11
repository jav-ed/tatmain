package com.example.quran.core.design.marks.emblems

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.marks.MarkCanvas
import com.example.quran.core.design.theme.QuranTheme

// The share of the medallion that its emblem takes: the mark is a square inside the circle, with air round it.
private const val EMBLEM_OF_MEDALLION = 0.75f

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

/**
 * An emblem in a circle of a soft wash of the theme, [size] wide. On a light page the wash is the one behind a chosen ayah (a cream of the gold). On a dark page it is the accent's own at the same
 * strength, because the gold of the highlight under an emblem in green or blue turns muddy there (Dark, Black and Contrast dark; Night tints its highlight with its accent already). The wash is made opaque
 * over what the medallion stands on ([behind]: a card, or the page), because the parts of the emblem are mixed into it and a transparent ground would give them no colour to mix into.
 */
@Composable
fun EmblemMedallion(
    kind: EmblemKind,
    size: Dp,
    modifier: Modifier = Modifier,
    behind: Color = QuranTheme.colors.surface,
    drawOn: Boolean = false,
    wakeAfterDrawOn: Boolean = false,
    wake: Int = 0,
) {
    val colors = QuranTheme.colors
    val wash = if (colors.isDark) colors.accent.copy(alpha = colors.highlight.alpha) else colors.highlight
    val ground = wash.compositeOver(behind)
    Box(modifier.size(size).background(ground, CircleShape), contentAlignment = Alignment.Center) {
        EmblemMark(kind, size * EMBLEM_OF_MEDALLION, behind = ground, drawOn = drawOn, wakeAfterDrawOn = wakeAfterDrawOn, wake = wake)
    }
}
