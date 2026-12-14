package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed

/** A narrow band of bounced light at the ridge. Below it the ink finder sees the original ground. */
internal fun DrawScope.hillside(shape: Path, ground: Color, tone: SkyTone) {
    val top = shape.getBounds().top
    drawPath(shape, Brush.verticalGradient(listOf(mixed(ground, tone.horizon, .23f), ground), top, top + 23f))
    drawPath(shape, tone.horizon, alpha = .20f, style = Stroke(.44f))
}

internal fun DrawScope.rootShadow(x: Float, y: Float, radius: Float, shade: Color) {
    val at = Offset(x, y)
    val wash = Brush.radialGradient(listOf(shade.copy(alpha = .46f), shade.copy(alpha = 0f)), at, radius)
    scale(1f, .16f, at) { drawCircle(wash, radius, at) }
}
