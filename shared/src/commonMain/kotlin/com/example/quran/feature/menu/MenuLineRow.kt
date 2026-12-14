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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * One line of the main menu: the icon of the feature, its name in the voice face, under it the quiet line of what it has to say, and at the end the figure (or, for
 * something that fills up over the day, a small ring). There is no chevron: the whole line is the way in, and the end of the line is kept for the figure.
 * A screen reader hears the line as one button, name first. The quiet line is kept to one line, except at the larger text sizes, where it may take three ("Maghrib in..." was cut).
 */
@Composable
internal fun MenuLineRow(line: MenuLine, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val glance = line.glance
    Row(
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = line.onOpen)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = LINE_HEIGHT)
            .padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        when (val mark = line.mark) {
            is MenuMark.Icon -> LucideIcon(mark.vector, colors.accent, size = IconSize.large)
            // The portrait is wider than the column of the icons. It is centred on the column and hangs over its sides, so the names of all lines still start at the same place.
            is MenuMark.Picture -> Box(Modifier.size(IconSize.large), contentAlignment = Alignment.Center) { PictureMark(mark.resource, Modifier.wrapContentSize(unbounded = true)) }
        }
        Column(Modifier.weight(1f)) {
            QuranText(line.name, typography.entry)
            glance.caption?.let { QuranText(it, typography.caption, color = colors.textSecondary, maxLines = if (isLargeText()) LARGE_TEXT_CAPTION_LINES else 1, overflow = TextOverflow.Ellipsis) }
        }
        val progress = glance.progress
        val figure = glance.figure
        when {
            progress != null -> ProgressRing(progress, track = colors.divider, filled = colors.ornament)
            figure != null -> QuranText(figure, typography.figure, color = if (line.live) colors.accent else colors.text)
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

// The width every icon of the menu takes, so the names of the lines stand on one line.

// High enough for a comfortable touch and for a line with a caption and a line without one to sit in the same rhythm.
private val LINE_HEIGHT = 68.dp
private val RING_SIZE = 26.dp
private val RING_STROKE = 3.dp
private const val LARGE_TEXT_CAPTION_LINES = 3
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
