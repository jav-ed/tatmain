package com.example.quran.core.design.components.controls.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.forTextScale
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** Use for a few pages where moving keyboard focus can safely switch the visible page. */
@Composable
fun NavigationTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    AdaptiveTabs(labels, selected, onSelect, modifier, navigation = true)
}

/** A short set of settings. Arrow focus alone must never change a saved preference. */
@Composable
fun ChoiceStrip(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    AdaptiveTabs(labels, selected, onSelect, modifier, navigation = false)
}

@Composable
private fun AdaptiveTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier, navigation: Boolean) {
    require(selected in labels.indices) { "Selected tab $selected is outside the available labels $labels" }
    val density = LocalDensity.current
    val style = QuranTheme.typography.label.forTextScale(density.fontScale)
    val measure = rememberTextMeasurer()
    val widths = remember(labels, style, measure) {
        labels.map { measure.measure(it, style, softWrap = false).size.width }
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val target = with(density) { Spacing.touchTarget.roundToPx() }
        val pad = with(density) { tabPadding(labels.size, navigation).roundToPx() }
        val required = widths.sumOf { maxOf(it + pad * 2, target) }
        if (required <= constraints.maxWidth) {
            UnderlinedStrip(labels, selected, onSelect, Modifier, navigation)
            return@BoxWithConstraints
        }
        // Try balanced rows first. The longest label in each column sets its share of the width.
        val inset = with(density) { Spacing.xs.roundToPx() }
        val weights = columnWidths(widths, constraints.maxWidth, target, inset)
        if (navigation) {
            TabGroup(
                labels.indices.toList(), selected, onSelect, stacked = weights.size == 1,
                shape = ControlStyle.inline, columns = weights.size,
                layout = { cell -> TabRows(labels.size, weights, Modifier, cell) },
            ) { index, chosen -> GridLabel(labels[index], chosen) }
        } else {
            TabRows(labels.size, weights, Modifier.selectableGroup()) { index, placement ->
                Box(
                    placement.selectable(selected == index, role = Role.Tab) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) { GridLabel(labels[index], index == selected) }
            }
        }
    }
}

private fun columnWidths(widths: List<Int>, available: Int, target: Int, inset: Int): List<Int> {
    for (count in (widths.size + 1) / 2 downTo 2) {
        val columns = MutableList(count) { target }
        widths.forEachIndexed { index, width ->
            val column = index % count
            columns[column] = maxOf(columns[column], width + inset * 2)
        }
        if (columns.max() * count <= available) return List(count) { 1 }
        if (columns.sum() <= available) return columns
    }
    return listOf(target)
}

@Composable
private fun TabRows(count: Int, weights: List<Int>, modifier: Modifier, cell: @Composable (Int, Modifier) -> Unit) {
    Column(modifier.fillMaxWidth()) {
        for (start in 0 until count step weights.size) {
            Row(Modifier.fillMaxWidth()) {
                for (index in start until minOf(start + weights.size, count)) {
                    cell(index, Modifier.weight(weights[index - start].toFloat()).clip(ControlStyle.inline))
                }
            }
        }
        HairlineDivider()
    }
}

@Composable
private fun GridLabel(label: String, chosen: Boolean) {
    val colors = QuranTheme.colors
    val line by animateColorAsState(if (chosen) colors.ornament else colors.ornament.copy(alpha = 0f), motionSpec())
    val fill by animateColorAsState(if (chosen) colors.highlight else colors.highlight.copy(alpha = 0f), motionSpec())
    Box(Modifier.fillMaxWidth().sizeIn(minHeight = Spacing.touchTarget).background(fill), contentAlignment = Alignment.Center) {
        TabLabel(label, chosen, Modifier.padding(horizontal = Spacing.xs))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(Spacing.xxs).background(line, CircleShape))
    }
}
