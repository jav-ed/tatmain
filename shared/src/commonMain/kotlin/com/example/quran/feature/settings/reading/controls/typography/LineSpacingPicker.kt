package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.selection.ChoiceTabs
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LineSpacing

@Composable
fun LineSpacingPicker(selected: LineSpacing, onSelect: (LineSpacing) -> Unit) {
    val c = QuranTheme.colors
    val shape = ControlStyle.standard
    ChoiceTabs(
        LineSpacing.entries, selected, onSelect, { it.displayName }, gap = Spacing.s, minWidth = 90.dp, shape = shape,
        surface = { choice, chosen ->
            val border by animateColorAsState(if (chosen) c.ornamentText else c.divider, motionSpec())
            Modifier.clip(shape).background(if (chosen) c.surface else c.background)
                .border(if (chosen) ControlStyle.emphasisWidth else HAIRLINE, border, shape).testTag("spacing-${choice.name}")
        },
    ) { choice, chosen ->
        val ink by animateColorAsState(if (chosen) c.ornamentText else c.textSecondary, motionSpec())
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(42.dp, 32.dp)) {
                    val gap = (5 + choice.ordinal * 3).dp.toPx()
                    for (line in -1..1) {
                        val y = center.y + line * gap
                        drawLine(ink, Offset(if (line == 0) size.width * 0.28f else 0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
                if (chosen) LucideIcon(LucideIcons.Check, ink, Modifier.align(Alignment.TopEnd).padding(end = Spacing.s), size = 14.dp)
            }
            QuranText(choice.displayName, QuranTheme.typography.label, Modifier.padding(top = Spacing.s), color = c.text, textAlign = TextAlign.Center)
        }
    }
}
