package com.example.quran.comparison

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composeunstyled.*
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.QuranIndication
import kotlin.math.roundToInt

@Composable
internal fun TrialTabs(period: Period, onSelect: (Period) -> Unit, custom: Boolean) {
    val c = QuranTheme.colors
    val shape = RoundedCornerShape(12.dp)
    UnstyledTabGroup(period, onSelect, Period.entries, Modifier.fillMaxWidth()) {
        TabList {
            val group = if (custom) Modifier.fillMaxWidth().clip(shape).background(c.highlight).padding(Spacing.xs)
                else Modifier.fillMaxWidth().drawBehind {
                    drawLine(c.divider, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                }.horizontalScroll(rememberScrollState()).offset(x = (-6).dp)
            Row(group) {
                for (p in Period.entries) {
                    val selected = p == period
                    val fill by animateColorAsState(if (selected && custom) c.surface else c.surface.copy(alpha = 0f), motionSpec())
                    val ink by animateColorAsState(if (selected) c.text else c.textSecondary, motionSpec())
                    val ring by animateColorAsState(if (selected) c.ornamentText else c.ornamentText.copy(alpha = 0f), motionSpec())
                    val segment = RoundedCornerShape(9.dp)
                    // The middle word needs more room at the large text setting.
                    val share = if (isLargeText() && p == Period.Afternoon) 1.25f else 1f
                    val tab = if (custom) Modifier.weight(share).clip(segment).background(fill).border(1.dp, ring, segment)
                        else Modifier.clip(RoundedCornerShape(10.dp))
                    Tab(
                        key = p, modifier = tab.heightIn(min = 44.dp).testTag("tab-${p.name}"),
                        indication = LocalIndication.current, contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.padding(horizontal = if (custom) Spacing.xs else 6.dp).heightIn(min = 44.dp).drawBehind {
                            if (selected && !custom) drawLine(c.ornament, Offset(0f, size.height - 1.dp.toPx()),
                                Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx())
                        }, contentAlignment = Alignment.Center) {
                            QuranText(p.name, QuranTheme.typography.label, color = ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrialSlider(
    value: Int, range: IntRange, description: String, valueText: String,
    change: (Int) -> Unit, custom: Boolean, modifier: Modifier,
) {
    require(range.first < range.last && value in range) { "$description needs a value in a non-empty interval. Received $value for $range" }
    val intervals = range.last - range.first
    val c = QuranTheme.colors
    val diameter = if (custom) 24.dp else 16.dp
    UnstyledSlider(
        value = value.toFloat(), onValueChange = { change(it.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(), steps = intervals - 1,
        modifier = modifier.fillMaxWidth().height(48.dp).semantics {
            contentDescription = description
            stateDescription = valueText
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(32.dp)) {
                val inset = diameter.toPx() / 2
                val span = size.width - 2 * inset
                val rtl = layoutDirection == LayoutDirection.Rtl
                fun x(fraction: Float) = inset + span * (if (rtl) 1f - fraction else fraction)
                if (custom) {
                    // A tick for each possible value, with taller marks every five.
                    for (n in range) {
                        val h = when {
                            n % 15 == 0 -> 11.dp
                            n % 5 == 0 -> 8.dp
                            else -> 4.dp
                        }.toPx()
                        val at = x((n - range.first).toFloat() / intervals)
                        drawLine(if (n <= value) c.text else c.edge, Offset(at, center.y - h), Offset(at, center.y + h),
                            if (n % 5 == 0) 1.5.dp.toPx() else 1.dp.toPx(), StrokeCap.Round)
                    }
                } else {
                    val cap = 1.5.dp.toPx()
                    drawLine(c.divider, Offset(cap, center.y), Offset(size.width - cap, center.y), cap * 2, StrokeCap.Round)
                    drawLine(c.accent, Offset(if (rtl) size.width - cap else cap, center.y), Offset(x(state.fraction), center.y), cap * 2, StrokeCap.Round)
                }
            }
        },
        thumb = { state ->
            val fill = if (custom) c.ornament else c.accent
            val halo by animateColorAsState(if (state.isDragging || state.isFocused) c.edge else c.edge.copy(alpha = 0f), motionSpec())
            Box(Modifier.size(diameter).drawBehind {
                drawCircle(halo, radius = size.width / 2 + Spacing.xs.toPx(), style = Stroke(1.dp.toPx()))
            }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(diameter).background(fill, CircleShape), contentAlignment = Alignment.Center) {
                    if (custom) Box(Modifier.size(Spacing.s).background(c.background, CircleShape))
                }
            }
        },
    )
}

@Composable
internal fun TrialSwitch(title: String, on: Boolean, change: (Boolean) -> Unit, custom: Boolean, modifier: Modifier) {
    val c = QuranTheme.colors
    val color by animateColorAsState(if (on) c.accent else c.accent.copy(alpha = 0f), motionSpec())
    val inset by animateDpAsState(if (on) 4.dp else 8.dp, motionSpec())
    UnstyledSwitch(on, change, modifier.fillMaxWidth(), indication = LocalIndication.current) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(title, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), Modifier.weight(1f))
            Track(Modifier.size(52.dp, 30.dp).clip(CircleShape).background(color)
                .border(1.5.dp, if (on) c.accent else c.edge, CircleShape).padding(inset)) {
                Thumb(Modifier.size(30.dp - inset * 2).background(if (on) c.onAccent else c.textSecondary.copy(alpha = 0.75f), CircleShape), motionSpec()) {
                    if (custom && on) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LucideIcon(LucideIcons.Check, c.text, size = 14.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrialButton(label: String, icon: ImageVector, enabled: Boolean, save: () -> Unit, custom: Boolean, modifier: Modifier) {
    val c = QuranTheme.colors
    val ink = if (custom && enabled) c.onFoot else if (enabled) c.text else c.disabled
    val surface = if (custom) Modifier.clip(RoundedCornerShape(14.dp)).background(if (enabled) c.foot else c.highlight)
        else Modifier.drawBehind { drawLine(if (enabled) c.text else c.divider, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
    UnstyledButton(
        onClick = save, enabled = enabled, modifier = modifier.then(surface).heightIn(min = 56.dp),
        indication = remember(ink) { QuranIndication(ink) },
        contentPadding = PaddingValues(horizontal = if (custom) Spacing.l else 0.dp, vertical = Spacing.s),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            QuranText(label, QuranTheme.typography.entry, color = ink, modifier = Modifier.weight(1f, fill = false).padding(end = Spacing.l))
            LucideIcon(icon, ink)
        }
    }
}
