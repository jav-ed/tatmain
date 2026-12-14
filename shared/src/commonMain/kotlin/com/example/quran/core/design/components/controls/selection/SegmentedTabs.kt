package com.example.quran.core.design.components.controls.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.Tab
import com.composeunstyled.TabList
import com.composeunstyled.UnstyledTabGroup
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.forTextScale
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** Keep each name intact at large text sizes, including when a translation has longer labels. */
@Composable
fun <T> ChoiceTabs(
    choices: List<T>, selected: T, onSelect: (T) -> Unit, label: (T) -> String,
    modifier: Modifier = Modifier, gap: Dp = 0.dp, minWidth: Dp = 48.dp,
    surface: @Composable (T, Boolean) -> Modifier,
    content: @Composable (T, Boolean) -> Unit,
) {
    require(selected in choices && choices.distinct().size == choices.size) { "Expected a unique set of choices containing $selected, got $choices" }
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = QuranTheme.typography.label.forTextScale(density.fontScale)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val longest = choices.maxOf { measure.measure(label(it), style, softWrap = false).size.width }
        val width = maxOf(minWidth, with(density) { longest.toDp() } + Spacing.s * 2)
        val stack = width * choices.size + gap * (choices.size - 1) > maxWidth
        UnstyledTabGroup(selected, onSelect, choices, Modifier.fillMaxWidth()) {
            TabList(orientation = if (stack) Orientation.Vertical else Orientation.Horizontal) {
                val cell: @Composable (T, Modifier) -> Unit = { choice, placement ->
                    val chosen = choice == selected
                    Tab(
                        key = choice, indication = LocalIndication.current, contentAlignment = Alignment.Center,
                        modifier = placement.then(surface(choice, chosen)).heightIn(min = 48.dp),
                    ) { content(choice, chosen) }
                }
                if (stack) {
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (choice in choices) cell(choice, Modifier.fillMaxWidth())
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (choice in choices) cell(choice, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = QuranTheme.colors
    val shape = RoundedCornerShape(9.dp)
    ChoiceTabs(
        labels.indices.toList(), selected, onSelect, labels::get,
        modifier.clip(RoundedCornerShape(12.dp)).background(c.highlight).padding(Spacing.xs),
        surface = { _, chosen ->
            val fill by animateColorAsState(if (chosen) c.surface else c.surface.copy(alpha = 0f), motionSpec())
            val ring by animateColorAsState(if (chosen) c.ornamentText else c.ornamentText.copy(alpha = 0f), motionSpec())
            Modifier.clip(shape).background(fill).border(1.dp, ring, shape)
        },
    ) { index, chosen ->
        val ink by animateColorAsState(if (chosen) c.text else c.onHighlightSecondary, motionSpec())
        QuranText(labels[index], QuranTheme.typography.label, Modifier.padding(Spacing.xs), color = ink, textAlign = TextAlign.Center)
    }
}
