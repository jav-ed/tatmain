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
import com.example.quran.core.design.scene.pictures.ellipse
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

// A cloud is four puffs: the place of each from the middle of the cloud and its half width and half height, in units of the sheet.
private val PUFFS = listOf(floatArrayOf(0f, 0f, 17f, 7f), floatArrayOf(-15f, 2.5f, 12f, 5.5f), floatArrayOf(14f, 2.5f, 13f, 5.8f), floatArrayOf(3f, -5.5f, 11f, 6.5f))

private val HEAVY_CLOUD = Color(200, 206, 216)

private fun DrawScope.drawClouds(tone: SkyTone, heavy: Boolean, horizonShare: Float, wordsBottom: Float, seconds: Float) {
    val unit = size.width / SHEET_WIDTH
    val dusk = mixed(tone.horizon, tone.nearLand, 0.5f)
    val color = if (heavy) mixed(HEAVY_CLOUD, dusk, 0.3f + 0.6f * tone.night) else mixed(Color.White, dusk, 0.25f + 0.6f * tone.night)
    val alpha = if (heavy) 0.8f - 0.25f * tone.night else 0.62f - 0.28f * tone.night
    val bandTop = max(BAND_TOP, wordsBottom + BAND_CLEARANCE)
    val bandBottom = max(bandTop, min(horizonShare, BAND_BOTTOM))
    repeat(if (heavy) 6 else 4) { index ->
        val scale = (if (heavy) 1.5f else 0.8f) + 0.22f * index
        val x = ((seconds * (3f + 1.6f * index) + index * 78f) % (SHEET_WIDTH + 160f) - 80f) * unit
        val place = if (heavy) 0.05f + 0.17f * index else 0.28f * index
        val y = size.height * (bandTop + (bandBottom - bandTop) * place) + if (index % 2 == 1) 6f * unit else 0f
        PUFFS.forEach { (dx, dy, rx, ry) -> ellipse(color.copy(alpha = alpha), Offset(x + dx * scale * unit, y + dy * scale * unit), rx * scale * unit, ry * scale * unit) }
    }
}

// The band of the sky the clouds keep to, as shares of the height: from 135 units, or under the date, down to 280 units or the horizon.
private const val BAND_TOP = 135f / SHEET_HEIGHT
private const val BAND_BOTTOM = 280f / SHEET_HEIGHT
private const val BAND_CLEARANCE = 0.03f
