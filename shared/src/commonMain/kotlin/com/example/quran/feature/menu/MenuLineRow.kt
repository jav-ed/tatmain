package com.example.quran.feature.menu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.parts.RowChevron
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/** Keep the time with its label when larger text needs the full width of the row. */
@Composable
internal fun MenuLineRow(line: MenuLine, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val glance = line.glance
    val inlineFigure = if (isLargeText()) null else glance.figure
    val figureInk = if (line.live) colors.accent else colors.textSecondary
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = line.onOpen)
            .heightIn(min = Spacing.touchTarget)
            .padding(start = Spacing.pageSide - Spacing.s, end = Spacing.pageSide)
            .padding(vertical = Spacing.s + Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        // Reserve the portrait’s actual width. Every label starts at the same place in both directions.
        Box(Modifier.width(PORTRAIT_SIDE), contentAlignment = Alignment.Center) {
            when (val mark = line.mark) {
                is MenuMark.Icon -> LucideIcon(mark.vector, colors.accent, size = IconSize.action)
                is MenuMark.Picture -> PictureMark(mark.resource)
            }
        }
        Column(Modifier.weight(1f)) {
            QuranText(line.name, type.compactEntry)
            glance.caption?.let { NoWidowText(it, type.caption, color = colors.textSecondary) }
            if (inlineFigure == null) glance.figure?.let { QuranText(it, type.figure, color = figureInk) }
        }
        when {
            glance.progress != null -> ProgressRing(glance.progress, track = colors.divider, filled = colors.ornament)
            inlineFigure != null -> QuranText(inlineFigure, type.figure, color = figureInk)
            else -> RowChevron()
        }
    }
}

// How far a day's portion has got, as a ring that closes: it reads at a glance and is as wide for 1 ayah a day as for 500.
@Composable
private fun ProgressRing(progress: Float, track: Color, filled: Color) {
    Canvas(Modifier.size(RING_SIZE)) {
        val stroke = Stroke(width = RING_STROKE.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
        val topLeft = Offset(inset, inset)
        drawArc(track, startAngle = 0f, sweepAngle = FULL_TURN, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // The ring begins at the top, as a clock does.
        if (progress > 0f) drawArc(filled, startAngle = -QUARTER_TURN, sweepAngle = FULL_TURN * progress, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
    }
}

private val RING_SIZE = 26.dp
private val RING_STROKE = 3.dp
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
