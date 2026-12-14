package com.example.quran.core.design.scene.movement

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.light.SHEET_WIDTH
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.max
import kotlin.math.min

/**
 * Clouds in the sky, drifting slowly from the left to the right between the sky and the land: four light ones, or six heavy grey ones when the weather is rain or snow ([heavy]). They keep to
 * the band of the sky under the date ([wordsBottom], a share of the height) and above the horizon ([horizonShare]), so a cloud never passes behind a word. At night they take the color of the
 * horizon and are fainter. They move with [time].
 */
@Composable
internal fun CloudLayer(tone: SkyTone, heavy: Boolean, horizonShare: Float, wordsBottom: Float, time: FloatState, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) { drawClouds(tone, heavy, horizonShare, wordsBottom, time.floatValue) }
}

// A single silhouette avoids the dark overlap of translucent ovals. The long tail leads the wind.
private val CLOUD = Path().apply {
    moveTo(-34f, 3f)
    cubicTo(-24f, 2f, -23f, -2f, -15f, -1f)
    cubicTo(-11f, -5f, -9f, -6f, -4f, -5f)
    cubicTo(2f, -14f, 11f, -10f, 14f, -4f)
    cubicTo(22f, -6f, 24f, 1f, 35f, 2f)
    cubicTo(24f, 5f, -15f, 7f, -34f, 3f)
    close()
}

private val HEAVY_CLOUD = Color(200, 206, 216)

private fun DrawScope.drawClouds(tone: SkyTone, heavy: Boolean, horizonShare: Float, wordsBottom: Float, seconds: Float) {
    val unit = size.width / SHEET_WIDTH
    val dusk = mixed(tone.horizon, tone.nearLand, 0.5f)
    val color = if (heavy) mixed(HEAVY_CLOUD, dusk, 0.3f + 0.6f * tone.night) else mixed(Color.White, dusk, 0.25f + 0.6f * tone.night)
    val alpha = if (heavy) 0.8f - 0.25f * tone.night else 0.62f - 0.28f * tone.night
    val bandTop = max(BAND_TOP, wordsBottom + BAND_CLEARANCE)
    val bandBottom = max(bandTop, min(horizonShare, BAND_BOTTOM))
    val edge = mixed(color, tone.body, if (heavy) .08f else .38f)
    val cloud = Brush.verticalGradient(listOf(edge, color, mixed(color, dusk, .48f)), -10f, 6f)
    repeat(if (heavy) 6 else 4) { index ->
        val scale = (if (heavy) 1.5f else 0.8f) + 0.22f * index
        val x = ((seconds * (3f + 1.6f * index) + index * 78f) % (SHEET_WIDTH + 160f) - 80f) * unit
        val place = if (heavy) 0.05f + 0.17f * index else 0.28f * index
        val y = size.height * (bandTop + (bandBottom - bandTop) * place) + if (index % 2 == 1) 6f * unit else 0f
        withTransform({
            translate(x, y)
            scale(scale * unit, scale * unit * (.6f + .1f * (index % 3)), Offset.Zero)
        }) { drawPath(CLOUD, cloud, alpha) }
    }
}

// The band of the sky the clouds keep to, as shares of the height: from 135 units, or under the date, down to 280 units or the horizon.
private const val BAND_TOP = 135f / SHEET_HEIGHT
private const val BAND_BOTTOM = 280f / SHEET_HEIGHT
private const val BAND_CLEARANCE = 0.03f
