package com.example.quran.feature.reader.aids

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.components.controls.buttons.PillButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** The edge of the list the ayah that plays lies beyond. */
enum class PlayingSide { Above, Below }

/**
 * Which edge of the list the item at [index] lies beyond, or null when any part of it is on screen: an ayah that shows only a sliver tells the reader where it is, and an ayah taller than the
 * screen is never "fully in view", so the follow's test (`isFullyVisible`) would keep the way back up for ever.
 */
fun LazyListState.sideOf(index: Int): PlayingSide? {
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty() || visible.any { it.index == index }) return null
    return if (index < visible.first().index) PlayingSide.Above else PlayingSide.Below
}

/**
 * The way back to the ayah that plays (feature A20): a small pill that stands over the text, on the edge the ayah lies beyond ([side]: at the top when it is above, at the bottom when it is below), with
 * an arrow that points to it and what it says ([label]). It is only there while the ayah is out of view, and a tap on it calls [onClick], which brings the ayah back. The reader keeps following the recitation
 * by itself; this is for the reader who moved on or back by hand, or whose recitation is paused so nothing pulls the list back.
 */
@Composable
fun BoxScope.BackToPlaying(side: PlayingSide?, label: String, onClick: () -> Unit) {
    // One visibility per edge: the pill leaves by the edge it came from and never slides across the text when the ayah moves from one side to the other.
    for (edge in PlayingSide.entries) {
        val above = edge == PlayingSide.Above
        val travel = { height: Int -> if (above) -height else height }
        AnimatedVisibility(
            visible = side == edge,
            modifier = Modifier.align(if (above) Alignment.TopCenter else Alignment.BottomCenter),
            enter = fadeIn(motionSpec(Motion.STANDARD_MILLIS)) + slideInVertically(motionSpec(Motion.STANDARD_MILLIS), travel),
            exit = fadeOut(motionSpec(Motion.QUICK_MILLIS)) + slideOutVertically(motionSpec(Motion.QUICK_MILLIS), travel),
        ) {
            Pill(if (above) LucideIcons.ArrowUp else LucideIcons.ArrowDown, label, onClick, Modifier.padding(Spacing.m))
        }
    }
}

@Composable
private fun Pill(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    PillButton(onClick, modifier) {
        LucideIcon(icon, colors.accent, size = IconSize.inline)
        QuranText(label, QuranTheme.typography.body, color = colors.text)
    }
}
