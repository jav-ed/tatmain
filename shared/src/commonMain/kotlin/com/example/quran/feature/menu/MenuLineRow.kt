package com.example.quran.feature.menu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.parts.RowChevron
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

@Composable
internal fun MenuIcon(mark: MenuMark) {
    when (mark) {
        is MenuMark.Icon -> LucideIcon(mark.vector, QuranTheme.colors.accent, size = IconSize.regular)
        is MenuMark.Picture -> PictureMark(mark.resource)
    }
}

@Composable
internal fun MenuLineRow(line: MenuLine, modifier: Modifier = Modifier, tile: Boolean = false) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val glance = line.glance
    val frame = if (tile) Modifier.clip(ControlStyle.card).background(colors.surface) else Modifier
    Row(
        modifier.then(frame).fillMaxWidth().clickable(role = Role.Button, onClick = line.onOpen)
            .heightIn(min = if (tile) Spacing.controlHeight else Spacing.touchTarget)
            .padding(horizontal = if (tile) Spacing.m else Spacing.xxs, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (tile) Spacing.s else Spacing.m),
    ) {
        if (glance.progress == null) MenuIcon(line.mark)
        else ProgressRing(glance.progress, track = colors.divider, filled = colors.ornament)
        Column(Modifier.weight(1f)) {
            QuranText(line.name, type.body.copy(fontWeight = FontWeight.Medium))
            if (!tile || glance.progress != null) {
                glance.caption?.let { NoWidowText(it, type.caption, color = colors.textSecondary) }
            }
        }
        glance.figure?.let { QuranText(it, type.body, color = colors.textSecondary) }
        if (!tile) RowChevron()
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

private val RING_SIZE = IconSize.regular
private val RING_STROKE = 3.dp
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
