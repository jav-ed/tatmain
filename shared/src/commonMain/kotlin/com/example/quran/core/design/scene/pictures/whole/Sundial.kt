package com.example.quran.core.design.scene.pictures.whole

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.light.SHEET_WIDTH
import com.example.quran.core.design.scene.pictures.PictureGround
import com.example.quran.core.design.scene.pictures.onSheet
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import com.example.quran.core.design.scene.time.smoothStep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

// The stone floor goes from a pale stone at the top to a deeper one at the bottom. The words stand on the top of it and the prayer line on the bottom.
private fun floorTop(tone: SkyTone): Color = mixed(tone.horizon, tone.farLand, 0.15f)
private fun floorBottom(tone: SkyTone): Color = mixed(tone.farLand, tone.nearLand, 0.6f)

internal val SUNDIAL_GROUND = PictureGround(
    behind = { tone, share -> mixed(floorTop(tone), floorBottom(tone), share) },
    underPrayerLine = { tone -> floorBottom(tone) },
)

// The gnomon stands at 280 units from the top of the sheet in the middle, and is 84 units tall: its shadow is as long as the sun is low.
private val GNOMON = Offset(90f, 280f)
private const val GNOMON_HEIGHT = 84f
private const val LONGEST_SHADOW = 190f

// The highest the sun and the moon climb, in degrees: the shadow at noon is 84 / tan(59 degrees) long.
private const val SUN_ELEVATION = 59f
private const val MOON_ELEVATION = 46f

private val DARK_INK = Color(31, 36, 32)
private val LIGHT_INK = Color(247, 239, 220)
private val SHADOW_COLOR = Color(22, 20, 18)

/**
 * The picture "Sundial": a stone floor seen from above with a gnomon in the lower middle. The shadow of the sun (at night of the moon) turns from the left at sunrise through the top to the
 * right at Maghrib, as long as the body is low and short at noon, and the dotted line is the way its tip goes over the day, with a ring at Dhuhr and one at Asr. No writing: the shadow
 * tells the hour, and the rings the two prayers whose time the shadow gives.
 */
@Composable
internal fun SundialPicture(sky: SkyMoment, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) { drawSundial(sky) }
}

private fun DrawScope.drawSundial(sky: SkyMoment) {
    val tone = sky.tone
    val top = floorTop(tone)
    drawRect(Brush.verticalGradient(listOf(top, floorBottom(tone))), size = size)
    val ink = if (top.luminance() > 0.2f) DARK_INK else LIGHT_INK
    onSheet(GNOMON.y / SHEET_HEIGHT, GNOMON.y) {
        drawGrain()
        drawTipPath(ink, sky)
        sky.lead(inFront = false)?.let { drawShadow(it) }
        drawCircle(ink.copy(alpha = 0.22f), 8f, GNOMON, style = Stroke(0.8f))
        val foot = GNOMON + Offset(.5f, 1f)
        drawCircle(Brush.radialGradient(listOf(SHADOW_COLOR.copy(alpha = .54f), SHADOW_COLOR.copy(alpha = 0f)),
            foot, 6.8f), 6.8f, foot)
        val brass = Brush.radialGradient(listOf(Color(0xFFF9E6AA), Color(0xFFB0873A), Color(0xFF795123)),
            GNOMON - Offset(1.6f, 1.8f), 6f)
        drawCircle(brass, 3.6f, GNOMON)
        drawCircle(Color(0xFFE9D08F), 1.2f, GNOMON - Offset(1f, 1f))
    }
}

// Grains of dust on the stone, the same on every device (a fixed seed): 70 dim dots over the lower part of the floor.
private fun DrawScope.drawGrain() {
    val random = Lcg(7)
    repeat(70) {
        val x = random.next() * SHEET_WIDTH
        val y = 160f + random.next() * 230f
        val radius = 0.5f + random.next() * 0.7f
        drawCircle(Color(60, 40, 20).copy(alpha = 0.04f + random.next() * 0.07f), radius, Offset(x, y))
    }
}

// Where the end of the shadow stands when the body is [share] of the way along its path and [height] high (0 on the horizon, 1 at the top), as a vector from the foot of the gnomon.
private fun shadowVector(share: Float, height: Float, topElevation: Float): Offset {
    val elevation = max(0.06f, topElevation * PI.toFloat() / 180f * max(height, 0f))
    val length = min(GNOMON_HEIGHT / tan(elevation), LONGEST_SHADOW)
    val angle = (-90f + 180f * share.coerceIn(0f, 1f)) * PI.toFloat() / 180f
    return Offset(sin(angle) * length, -cos(angle) * length)
}

// The way the tip of the shadow goes over the day as a dotted line, with a ring where it stands at Dhuhr and at Asr.
private fun DrawScope.drawTipPath(ink: Color, sky: SkyMoment) {
    fun tip(share: Float) = GNOMON + shadowVector(share, sin(PI.toFloat() * share), SUN_ELEVATION)
    val path = Path().apply {
        for (step in 0..TIP_STEPS) {
            val share = 0.07f + 0.86f * step / TIP_STEPS
            val point = tip(share)
            if (step == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        }
    }
    drawPath(path, ink.copy(alpha = 0.3f), style = Stroke(0.9f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.2f, 3.2f))))
    listOf(sky.dhuhrShare, sky.asrShare).forEach { drawCircle(ink.copy(alpha = 0.5f), 2.4f, tip(it), style = Stroke(0.8f)) }
}

// The shadow of the sun or the moon: a long narrow shape from the foot of the gnomon that widens a little and fades toward its end, and fades in over the first stretch of the path.
private fun DrawScope.drawShadow(body: Body) {
    val vector = shadowVector(body.arc.share, body.arc.height, if (body.isSun) SUN_ELEVATION else MOON_ELEVATION)
    val length = hypot(vector.x, vector.y)
    val normal = Offset(-vector.y / length, vector.x / length)
    val tip = GNOMON + vector
    val widthAtFoot = 3f
    val widthAtTip = 3f + 0.06f * length
    val rising = smoothStep(sin(PI.toFloat() * body.arc.share.coerceIn(0f, 1f)) / 0.05f)
    val alpha = (if (body.isSun) 0.5f else 0.34f) * body.opacity * rising
    drawLine(SHADOW_COLOR.copy(alpha = alpha * .32f), GNOMON, GNOMON + vector * .22f, widthAtFoot * 1.5f)
    val shape = Path().apply {
        moveTo(GNOMON.x + normal.x * widthAtFoot, GNOMON.y + normal.y * widthAtFoot)
        lineTo(tip.x + normal.x * widthAtTip, tip.y + normal.y * widthAtTip)
        lineTo(tip.x - normal.x * widthAtTip, tip.y - normal.y * widthAtTip)
        lineTo(GNOMON.x - normal.x * widthAtFoot, GNOMON.y - normal.y * widthAtFoot)
        close()
    }
    drawPath(shape, Brush.linearGradient(listOf(SHADOW_COLOR.copy(alpha = alpha), SHADOW_COLOR.copy(alpha = 0f)), start = GNOMON, end = tip))
}

private const val TIP_STEPS = 40
