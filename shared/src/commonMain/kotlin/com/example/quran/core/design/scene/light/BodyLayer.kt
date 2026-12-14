package com.example.quran.core.design.scene.light

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.pow
import kotlin.math.sin

/**
 * Where the path of the sun and the moon runs in a picture, as shares of the height of the screen: [base] is the line the body rises from and sets at (a little under the land, so the
 * land hides the foot of the path), [apex] is the top of the path and [frontBase] the flatter foot of the path when the body stands in front of the picture. The path stays under the date.
 */
internal class BodyPath(val base: Float, val apex: Float, val frontBase: Float) {
    /**
     * The top of the path for a body of [radius] that stands [lower] under the apex and rises from [foot] (all shares of the height). The date grows with the text size, so where it ends
     * lower than the path was drawn for, the top of the path is pushed down to keep the body clear of it by [BODY_CLEARANCE], but never closer than [MIN_RISE] to the foot, so the path
     * stays an arch.
     */
    fun topFor(radius: Float, lower: Float, foot: Float, wordsBottom: Float): Float =
        (apex + lower).coerceAtLeast(wordsBottom + BODY_CLEARANCE + radius).coerceAtMost(foot - MIN_RISE)
}

/** How the sun and the moon are drawn: with a soft halo, as flat round shapes of the poster, or as light only (a wide glow with a small core: a spark for the sun, a small moon of its phase). */
internal enum class BodyStyle { Glow, Flat, LightOnly }

/**
 * The sun or the moon on its path, drawn behind the land of the picture or in front of it ([inFront]), clear of the date that ends at [wordsBottom] of the height. While the picture moves
 * ([time] runs) the halo breathes a little.
 */
@Composable
internal fun BodyLayer(
    body: Body?, tone: SkyTone, moon: MoonShape, path: BodyPath, style: BodyStyle, inFront: Boolean, wordsBottom: Float, time: FloatState, modifier: Modifier = Modifier,
) {
    if (body == null) return
    Canvas(modifier.fillMaxSize()) { drawBody(body, tone, moon, path, style, inFront, wordsBottom, time.floatValue) }
}

/** The large moon of the picture "Moon of the month": a third of the width across, in the middle of the sky under the date, with a soft halo. */
@Composable
internal fun LargeMoonLayer(tone: SkyTone, moon: MoonShape, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.47f)
        val radius = size.width * 0.17f
        val halo = radius * 1.1f * SUN_HALO
        drawCircle(Brush.radialGradient(listOf(tone.body.copy(alpha = 0.55f), tone.body.copy(alpha = 0f)), center, halo), halo, center)
        // Earthshine outlines the dark limb without changing the phase.
        drawCircle(tone.body.copy(alpha = .18f), radius, center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(radius * .014f))
        drawMoon(center, radius, tone.body, moon)
    }
}

/** How far across the screen a body stands at [share] of its path: from 12 % of the width at the rise to 88 % at the set. */
internal fun bodyX(share: Float): Float = 0.12f + 0.76f * share

private fun DrawScope.drawBody(body: Body, tone: SkyTone, moon: MoonShape, path: BodyPath, style: BodyStyle, inFront: Boolean, wordsBottom: Float, seconds: Float) {
    val height = body.arc.height
    val radius = size.width * BODY_RADIUS
    val foot = if (inFront) path.frontBase else path.base
    val base = foot * size.height
    val apex = path.topFor(radius / size.height, if (body.isSun) 0f else MOON_LOWER, foot, wordsBottom) * size.height
    val center = Offset(size.width * bodyX(body.arc.share), base - (base - apex) * height)
    val color = body.colorIn(tone)
    val breath = 1f + BREATH * sin(seconds * BREATH_SPEED)
    when (style) {
        BodyStyle.Glow -> drawGlowBody(body, moon, center, radius, color, inFront, breath)
        BodyStyle.Flat -> drawFlatBody(body, tone, moon, center, radius * FLAT_GROWTH, color, breath)
        BodyStyle.LightOnly -> drawLightOnly(body, tone, moon, center, color, inFront)
    }
}

private fun DrawScope.drawGlowBody(body: Body, moon: MoonShape, center: Offset, radius: Float, color: Color, inFront: Boolean, breath: Float) {
    // In front of the picture the halo is softer: it lies over the land and the trees, and a bright haze there would smear.
    val haloAlpha = (if (body.isSun) 0.55f else 0.35f) * body.opacity * (if (inFront) 0.55f else 1f)
    val halo = radius * (if (body.isSun) SUN_HALO else MOON_HALO) * breath
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = haloAlpha), color.copy(alpha = 0f)), center, halo), halo, center)
    if (body.isSun) {
        drawCircle(color.copy(alpha = .14f * body.opacity), radius * 1.24f, center)
        val core = mixed(color, Color.White, .46f)
        drawCircle(Brush.verticalGradient(listOf(core, color), center.y - radius, center.y + radius),
            radius, center, alpha = body.opacity)
    } else drawMoon(center, radius, color, moon, body.opacity)
}

// The poster's sun: two flat rings round a round disc, no gradient anywhere.
private fun DrawScope.drawFlatBody(body: Body, tone: SkyTone, moon: MoonShape, center: Offset, radius: Float, color: Color, breath: Float) {
    drawCircle(color.copy(alpha = 0.12f * body.opacity), radius * 2.6f * breath, center)
    drawCircle(color.copy(alpha = 0.2f * body.opacity), radius * 1.8f * breath, center)
    if (body.isSun) drawCircle(color.copy(alpha = body.opacity), radius, center) else drawMoon(center, radius, tone.body, moon, body.opacity)
}

// Light only: one wide glow that is strongest when the body is low (and the sun's is the stronger), with the sun's small core or a small moon in it.
private fun DrawScope.drawLightOnly(body: Body, tone: SkyTone, moon: MoonShape, center: Offset, color: Color, inFront: Boolean) {
    val unit = size.width / SHEET_WIDTH
    val strength = if (body.isSun) 0.85f * (1f + 0.5f * (1f - body.arc.height)) else 0.3f * (0.15f + 0.85f * tone.night)
    val alpha = (strength * body.opacity * (if (inFront) 0.6f else 1f)).coerceIn(0f, 1f)
    val reach = size.width * LIGHT_ONLY_REACH
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), center, reach), reach, center)
    if (body.isSun) {
        drawCircle(color.copy(alpha = 0.9f * body.opacity), 5f * unit, center)
    } else {
        drawMoon(center, size.width * LIGHT_ONLY_MOON, tone.body, moon, 0.9f * body.opacity * (0.3f + 0.7f * tone.night))
    }
}

/** The color a body is drawn in under this light: the sun is warmer the lower it stands, the moon keeps the color of the light. */
internal fun Body.colorIn(tone: SkyTone): Color = if (isSun) warmed(tone.body, arc.height) else tone.body

// At the horizon the sun is the color of a sunset, at the top of its path the color of the light.
private val SUNSET = Color(0xFFF6AA5F)

private fun warmed(color: Color, height: Float): Color = mixed(color, SUNSET, ((1f - height).pow(2) * 0.7f).coerceIn(0f, 1f))

private const val BODY_RADIUS = 0.065f

// The room a body keeps from the foot of the date, and the least an arch rises, both as shares of the height.
private const val BODY_CLEARANCE = 0.03f
private const val MIN_RISE = 0.03f
private const val SUN_HALO = 3.2f
private const val MOON_HALO = 2.6f
private const val FLAT_GROWTH = 1.15f
private const val LIGHT_ONLY_REACH = 0.5f
private const val LIGHT_ONLY_MOON = 0.045f

// The halo of a picture that moves breathes by 4 % about once in seven seconds.
private const val BREATH = 0.04f
private const val BREATH_SPEED = 0.91f

// The moon travels a little lower than the sun, so the two never share a place in the sky.
private const val MOON_LOWER = 0.015f
