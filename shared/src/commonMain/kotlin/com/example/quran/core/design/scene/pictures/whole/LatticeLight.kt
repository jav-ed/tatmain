package com.example.quran.core.design.scene.pictures.whole

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import com.example.quran.core.design.scene.light.SHEET_WIDTH
import com.example.quran.core.design.scene.light.colorIn
import com.example.quran.core.design.scene.pictures.PictureGround
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

// A plain wall in the colors of the land, deeper toward the bottom. The words stand on the top of it; the prayer line stands on the bottom, where the light may lie.
private fun wallTop(tone: SkyTone): Color = mixed(tone.farLand, tone.nearLand, 0.35f)
private fun wallBottom(tone: SkyTone): Color = mixed(tone.nearLand, Color(44, 30, 18), 0.4f * (1f - tone.night))

internal val LATTICE_GROUND = PictureGround(
    behind = { tone, share -> mixed(wallTop(tone), wallBottom(tone), share) },
    underPrayerLine = { tone -> mixed(wallBottom(tone), tone.body, 0.25f * tone.lit) },
)

private val DAY_INK = Color(30, 20, 10)
private val NIGHT_INK = Color(6, 8, 16)
private val SUN_WHITE = Color(255, 248, 226)
private val MOON_BLUE = Color(176, 196, 236)

/**
 * The picture "Lattice light": a wall, and on it the patch of light that comes through a screen of overlapping circles. The patch is round and soft, warm for the sun and cool and faint for
 * the moon; it moves across the wall from the left at sunrise to the right at Maghrib, higher the higher the body stands, and the pattern of the screen slides and turns across it with
 * the hour. It stays under [wordsBottom] (the date of the home, the phrase of the adhan screen), as the sun does in the other pictures.
 */
@Composable
internal fun LatticePicture(sky: SkyMoment, wordsBottom: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) { drawLattice(sky, wordsBottom) }
}

private fun DrawScope.drawLattice(sky: SkyMoment, wordsBottom: Float) {
    val tone = sky.tone
    val top = wallTop(tone)
    drawRect(Brush.verticalGradient(listOf(top, wallBottom(tone))), size = size)
    val body = sky.lead(inFront = false) ?: return
    val unit = size.width / SHEET_WIDTH
    val low = 1f - body.arc.height
    val share = body.arc.share
    val radiusX = (58f + 30f * low) * unit
    val radiusY = (76f + 20f * low) * unit
    val turn = (share - 0.5f) * 34f
    // The patch keeps clear of the foot of the date: the largest text size pushes it down.
    val center = Offset(size.width * (0.18f + 0.64f * share), max(size.height * (0.72f - 0.2f * body.arc.height), size.height * (wordsBottom + CLEARANCE) + radiusY))
    val light = if (body.isSun) mixed(body.colorIn(tone), SUN_WHITE, 0.4f) else mixed(tone.body, MOON_BLUE, 0.6f)
    val strength = body.opacity * (if (body.isSun) 1f else MOON_SHARE)
    withTransform({ rotate(turn, center); scale(1f, radiusY / radiusX, center) }) {
        // The soft penumbra continues past the last sharp line of the screen.
        val outer = radiusX * 1.48f
        drawCircle(Brush.radialGradient(listOf(light.copy(alpha = .19f * strength), light.copy(alpha = 0f)),
            center, outer), outer, center)
        drawCircle(
            Brush.radialGradient(0f to light.copy(alpha = 0.9f * strength), 0.7f to light.copy(alpha = 0.45f * strength), 1f to light.copy(alpha = 0f), center = center, radius = radiusX),
            radiusX, center,
        )
    }
    val ink = if (top.luminance() > 0.2f) DAY_INK else NIGHT_INK
    drawScreen(ink, body.opacity, center, radiusX, radiusY, turn, Offset(-share * 50f * unit, body.arc.height * 10f * unit), unit)
}

// The screen: circles of 8 units on a grid of 16, one on every corner and one in the middle of every cell, drawn only where the patch lights them, more faintly toward its edge. The grid is
// turned by [turn] degrees about the corner of the screen and moved by [shift], so it slides across the patch as the hour passes.
private fun DrawScope.drawScreen(ink: Color, opacity: Float, center: Offset, radiusX: Float, radiusY: Float, turn: Float, shift: Offset, unit: Float) {
    val cell = 16f * unit
    val angle = turn * PI.toFloat() / 180f
    val cosA = cos(angle)
    val sinA = sin(angle)
    // The place of a point of the grid on the screen, and where the middle of the patch lies in the grid: the reach is wide enough to cover the whole patch.
    fun onScreen(x: Float, y: Float) = Offset(shift.x + x * cosA - y * sinA, shift.y + x * sinA + y * cosA)
    val aroundX = ((center.x - shift.x) * cosA + (center.y - shift.y) * sinA) / cell
    val aroundY = (-(center.x - shift.x) * sinA + (center.y - shift.y) * cosA) / cell
    val reach = (max(radiusX, radiusY) / cell).toInt() + 3
    for (i in floor(aroundX).toInt() - reach..floor(aroundX).toInt() + reach) {
        for (j in floor(aroundY).toInt() - reach..floor(aroundY).toInt() + reach) {
            for (offset in listOf(0f, 0.5f)) {
                val at = onScreen((i + offset) * cell, (j + offset) * cell)
                // How far from the middle of the patch the circle lies, as a share of the patch, in the turned frame of the patch.
                val dx = (at.x - center.x) * cos(-angle) - (at.y - center.y) * sin(-angle)
                val dy = (at.x - center.x) * sin(-angle) + (at.y - center.y) * cos(-angle)
                val distance = hypot(dx / radiusX, dy / radiusY)
                if (distance >= 1f) continue
                drawCircle(ink.copy(alpha = SCREEN_ALPHA * opacity * mask(distance)), 8f * unit, at, style = Stroke(0.9f * unit))
            }
        }
    }
}

// The patch is whole in its middle, a little weaker at 55 % of its reach and gone at its edge.
private fun mask(distance: Float): Float = if (distance < 0.55f) 1f - 0.2f * distance / 0.55f else 0.8f * (1f - (distance - 0.55f) / 0.45f)

private const val CLEARANCE = 0.02f
private const val MOON_SHARE = 0.55f
private const val SCREEN_ALPHA = 0.44f
