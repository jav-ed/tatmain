package com.example.quran.comparison

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.composeunstyled.*
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranIndication
import com.example.quran.core.design.theme.QuranTheme

@Composable
internal fun TrialTabs(period: Period, onSelect: (Period) -> Unit, custom: Boolean) {
    val c = QuranTheme.colors
    if (custom) {
        SegmentedTabs(Period.entries.map { it.name }, period.ordinal, { onSelect(Period.entries[it]) })
        return
    }
    UnstyledTabGroup(period, onSelect, Period.entries, Modifier.fillMaxWidth()) {
        TabList {
            val group = Modifier.fillMaxWidth().drawBehind {
                drawLine(c.divider, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }.horizontalScroll(rememberScrollState()).offset(x = (-6).dp)
            Row(group) {
                for (p in Period.entries) {
                    val selected = p == period
                    val ink by animateColorAsState(if (selected) c.text else c.textSecondary, motionSpec())
                    val tab = Modifier.clip(RoundedCornerShape(10.dp))
                    Tab(
                        key = p, modifier = tab.heightIn(min = 44.dp),
                        indication = LocalIndication.current, contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.padding(horizontal = 6.dp).heightIn(min = 44.dp).drawBehind {
                            if (selected) drawLine(c.ornament, Offset(0f, size.height - 1.dp.toPx()),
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
internal fun TrialSwitch(title: String, on: Boolean, change: (Boolean) -> Unit, modifier: Modifier) {
    val c = QuranTheme.colors
    val color by animateColorAsState(if (on) c.accent else c.accent.copy(alpha = 0f), motionSpec())
    val inset by animateDpAsState(if (on) 4.dp else 8.dp, motionSpec())
    UnstyledSwitch(on, change, modifier.fillMaxWidth(), indication = LocalIndication.current) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(title, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), Modifier.weight(1f))
            Track(Modifier.size(52.dp, 30.dp).clip(CircleShape).background(color)
                .border(1.5.dp, if (on) c.accent else c.edge, CircleShape).padding(inset)) {
                Thumb(Modifier.size(30.dp - inset * 2).background(if (on) c.onAccent else c.textSecondary.copy(alpha = 0.75f), CircleShape), motionSpec()) {
                    if (on) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LucideIcon(LucideIcons.Check, c.accent, size = 14.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrialButton(label: String, icon: ImageVector, enabled: Boolean, save: () -> Unit, modifier: Modifier) {
    val c = QuranTheme.colors
    val ink = if (enabled) c.onFoot else c.disabled
    val surface = Modifier.clip(RoundedCornerShape(14.dp)).background(if (enabled) c.foot else c.highlight)
    UnstyledButton(
        onClick = save, enabled = enabled, modifier = modifier.then(surface).heightIn(min = 56.dp),
        indication = remember(ink) { QuranIndication(ink) },
        contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            QuranText(label, QuranTheme.typography.entry, color = ink, modifier = Modifier.weight(1f, fill = false).padding(end = Spacing.l))
            LucideIcon(icon, ink)
        }
    }
}
