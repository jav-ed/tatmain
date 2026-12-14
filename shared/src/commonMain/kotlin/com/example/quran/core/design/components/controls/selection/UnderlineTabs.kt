package com.example.quran.core.design.components.controls.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.SIDEWAYS_FADE_LENGTH
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.sidewaysScrollFade
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

/**
 * A compact strip for explicit activation. A null selection leaves the underline hidden.
 * Use [NavigationTabs] when moving keyboard focus should switch pages.
 */
@Composable
fun UnderlineTabs(labels: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    UnderlinedStrip(labels, selected, onSelect, modifier, navigation = false, spread = false)
}

@Composable
internal fun UnderlinedStrip(labels: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier, navigation: Boolean, spread: Boolean = true) {
    require(labels.isNotEmpty()) { "An underlined strip needs at least one label" }
    require(selected == null || selected in labels.indices) { "Tab $selected does not exist, there are ${labels.size}: $labels" }
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Scroll and underline share a logical start edge, including when the row runs right to left.
    val starts = remember(labels.size) { mutableStateListOf(*Array(labels.size) { NOT_PLACED }) }
    val widths = remember(labels.size) { mutableStateListOf(*Array(labels.size) { NOT_PLACED }) }
    // The name the line goes to, once it is placed in the row. With none chosen the line has no width.
    val target = selected?.takeIf { starts[it] != NOT_PLACED }
    val start = target?.let { starts[it] } ?: 0f
    val width = target?.let { widths[it] } ?: 0f
    val placed = target != null
    // The first time the line is placed it is put where it belongs and does not glide there from the start of the row; every choice after that glides.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(placed) { if (placed) settled = true }
    val spec = if (settled) motionSpec<Float>(Motion.STANDARD_MILLIS) else snap()
    val lineStart by animateFloatAsState(start, spec)
    val lineWidth by animateFloatAsState(width, spec)
    val inset = tabPadding(labels.size, navigation)
    val pad = with(density) { inset.toPx() }
    val offset = if (spread) 0f else pad
    val fade = with(density) { SIDEWAYS_FADE_LENGTH.toPx() }
    val scroll = rememberScrollState()
    // The room the row has, in pixels, so that a name chosen beyond its edge (the row scrolls at a large text size) is brought into view and not left half cut under its line.
    var room by remember { mutableIntStateOf(0) }
    // A font change can move the selected label without changing the selection or the window.
    LaunchedEffect(target, start, width, room, scroll.maxValue, offset, fade) {
        if (target == null || room == 0 || scroll.maxValue == 0 || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        // A visible tab can still be under the edge fade. Reserve that space on each side when it fits.
        val insetPx = minOf(fade, ((room - width) / 2).coerceAtLeast(0f))
        val minScroll = start - offset + width + insetPx - room
        val maxScroll = start - offset - insetPx
        val destination = when {
            scroll.value < minScroll -> minScroll
            scroll.value > maxScroll -> maxScroll
            else -> return@LaunchedEffect
        }
        scroll.animateScrollTo(destination.roundToInt().coerceIn(0, scroll.maxValue), spec)
    }
    BoxWithConstraints(modifier.fillMaxWidth().onSizeChanged { room = it.width }) {
        val available = maxWidth
        HairlineDivider(Modifier.align(Alignment.BottomStart))
        // The row is a scroll container only where the names do not fit (the maximum is unknown until the first layout, so it starts as one). A row that fits would otherwise say "scrollable" to a
        // screen reader and be the container that a test's scroll-to-this-name acts on, instead of the page that has to move.
        Box(Modifier.fillMaxWidth().sidewaysScrollFade(scroll).horizontalScroll(scroll, enabled = scroll.maxValue > 0)) {
            fun position(index: Int) = Modifier.onGloballyPositioned {
                val fromLeft = it.positionInParent().x
                val rowWidth = checkNotNull(it.parentLayoutCoordinates) { "A tab must have a parent row" }.size.width
                starts[index] = if (rtl) rowWidth - fromLeft - it.size.width else fromLeft
                widths[index] = it.size.width.toFloat()
            }
            if (navigation) {
                TabGroup(labels.indices.toList(), checkNotNull(selected), onSelect, stacked = false, shape = ControlStyle.inline, layout = { cell ->
                    Row(Modifier.widthIn(min = available), horizontalArrangement = Arrangement.SpaceBetween) {
                        labels.indices.forEach { index -> cell(index, position(index).clip(ControlStyle.inline)) }
                    }
                }) { index, chosen ->
                    TabLabel(labels[index], chosen, Modifier.padding(horizontal = inset))
                }
            } else {
                // Short sets use the whole row. A long scrolling strip starts on the page margin.
                val placement = if (spread) Modifier.widthIn(min = available) else Modifier.offset(x = -TAB_PAD)
                Row(placement.selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
                    labels.forEachIndexed { index, label ->
                        val target = if (spread) Modifier.sizeIn(minWidth = Spacing.touchTarget, minHeight = Spacing.touchTarget) else Modifier
                        Tab(label, index == selected, { onSelect(index) }, position(index).then(target))
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset((lineStart + pad - offset).roundToInt(), 0) }
                    .width(with(density) { (lineWidth - 2 * pad).coerceAtLeast(0f).toDp() })
                    .height(LINE_HEIGHT)
                    .clip(CircleShape)
                    .background(colors.ornament),
            )
        }
    }
}

@Composable
private fun Tab(label: String, chosen: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Spacing.compactTarget)
            .clip(ControlStyle.inline)
            .selectable(selected = chosen, role = Role.Tab, onClick = onClick)
            .padding(horizontal = TAB_PAD),
        contentAlignment = Alignment.Center,
    ) {
        TabLabel(label, chosen)
    }
}

@Composable
internal fun TabLabel(label: String, chosen: Boolean, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val ink by animateColorAsState(if (chosen) colors.text else colors.textSecondary, motionSpec(Motion.QUICK_MILLIS))
    QuranText(label, QuranTheme.typography.label, modifier, color = ink)
}

private val NOT_PLACED = Float.NEGATIVE_INFINITY
internal fun tabPadding(count: Int, navigation: Boolean) = when {
    !navigation -> TAB_PAD
    count > 4 -> Spacing.xs
    else -> Spacing.m
}

private val TAB_PAD = 6.dp
private val LINE_HEIGHT = 2.dp
