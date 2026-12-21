package com.example.quran.core.design.components.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.example.quran.core.design.components.controls.buttons.StepArrow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing

/** One of the two arrows of a [StepHeader]: what a screen reader calls it, whether there is a place to go to and what a tap does. */
class Step(val description: String, val enabled: Boolean, val onClick: () -> Unit)

/**
 * A name that has an arrow at each end to move it to the one before or after (a month, a year). The arrows are level with the first line of the name ([titleStyle] is its style) and stay
 * where they are while the name and the [lines] under it change; an arrow with nowhere to go is dimmed and in its place, see [StepArrow]. The name has the room between the arrows and the
 * [lines] have the whole width: a month that falls in two months of the other calendar did not fit between the arrows, and its year stood alone on a second line (2026-10-22).
 * [contentModifier] is how the name and the lines come in (the month page of the prayer times slides them in with its table); the arrows are not part of it.
 */
@Composable
fun StepHeader(
    titleStyle: TextStyle,
    previous: Step,
    next: Step,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    lines: @Composable ColumnScope.() -> Unit = {},
) {
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.align(Alignment.TopStart)) { StepArrow(LucideIcons.ChevronLeft, previous.description, previous.enabled, previous.onClick, besideText = titleStyle) }
        Column(contentModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            // Reserve the same space that StepArrow receives on each side.
            Box(Modifier.padding(horizontal = Spacing.touchTarget)) { title() }
            lines()
        }
        Box(Modifier.align(Alignment.TopEnd)) { StepArrow(LucideIcons.ChevronRight, next.description, next.enabled, next.onClick, besideText = titleStyle) }
    }
}
