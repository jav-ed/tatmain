package com.example.quran.feature.settings.reading.controls.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.ThemePalette
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.ThemeMode
import com.example.quran.core.settings.themeMode

/**
 * What the reader has chosen, as pages standing under the sky: one page by day or by night, or a light and a dark one side by side while the phone decides (owner, 2026-12-22). The sky follows
 * the choice and keeps its own colors in every theme, as the pictures of the home do. A picture only: the papers under it are the choice, and they carry the names.
 */
@Composable
internal fun ThemeStage(settings: ReadingSettings, modifier: Modifier = Modifier) {
    val mode = settings.themeMode
    val night by animateFloatAsState(if (mode == ThemeMode.Light) 0f else if (mode == ThemeMode.Dark) 1f else .5f, motionSpec(Motion.SLOW_MILLIS))
    // The page that leaves keeps its own paper on the way out.
    val light = (if (mode == ThemeMode.Light) settings.theme else settings.lightTheme).palette
    val dark = (if (mode == ThemeMode.Dark) settings.theme else settings.darkTheme).palette
    Canvas(modifier.fillMaxWidth().height(HEIGHT).clip(RoundedCornerShape(CORNER))) {
        drawSky(night)
        standing(light, between(night, .5f, .5f - APART, -.5f), night)
        standing(dark, between(night, 1.5f, .5f + APART, .5f), night)
    }
}

// A page alone stands wider than one of a pair. It goes on below the foot of the picture, so only its top is round.
private fun DrawScope.standing(palette: ThemePalette, center: Float, night: Float) {
    val width = between(night, ALONE.toPx(), PAIR.toPx(), ALONE.toPx())
    val left = size.width * center - width / 2
    if (left > size.width || left + width < 0f) return
    val top = PAGE_TOP.toPx()
    val radius = CornerRadius(PAGE_CORNER.toPx())
    for (step in 1..SHADOW_STEPS) {
        val spread = step * 2.dp.toPx()
        drawRoundRect(Color.Black.copy(alpha = .05f), Offset(left - spread, top - spread / 2), Size(width + spread * 2, size.height), CornerRadius(radius.x + spread))
    }
    val page = Path().apply { addRoundRect(RoundRect(left, top, left + width, size.height + radius.y, radius)) }
    clipPath(page) { inset(left, top, size.width - left - width, 0f) { drawLargePage(palette) } }
    drawPath(page, palette.ink.copy(alpha = .16f), style = Stroke(1.dp.toPx()))
}

private val HEIGHT = 212.dp
private val CORNER = 20.dp
private val PAGE_TOP = 34.dp
private val PAGE_CORNER = 14.dp
private val ALONE = 164.dp
private val PAIR = 118.dp

/** How far each page of a pair stands from the middle, as a share of the width. */
private const val APART = .195f
private const val SHADOW_STEPS = 5
