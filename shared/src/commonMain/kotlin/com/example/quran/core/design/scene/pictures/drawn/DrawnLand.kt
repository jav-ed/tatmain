package com.example.quran.core.design.scene.pictures.drawn

import com.example.quran.core.design.scene.SceneCamera
import com.example.quran.core.design.scene.WaterSurface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import com.example.quran.core.design.scene.pictures.sky.escarpment
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.backdrop.rememberSceneSeconds
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.scene.drawing.DrawingLayer
import com.example.quran.core.scene.drawing.LocalCallShare
import com.example.quran.core.scene.drawing.LocalDrawings
import com.example.quran.core.scene.drawing.OurDrawing
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed

/**
 * The land of a drawn place ([OurDrawing], read into [LocalDrawings]) painted in the light of the hour, the far layer in the far land's color and each nearer one darker, the nearest darkest.
 * By day the walls get a lit edge and a shadow side so the houses read; as the light goes the lamps burn and the windows light, the more the darker it is. A sea ([DrawnShapes.water]) takes
 * the sky's color and shows the lit windows and lamps again on it. While the place answers a call ([LocalCallShare]) its windows light one by one as the call goes on, and by day doves
 * circle the minaret ([drawDoves]); where animations are removed they stand still.
 */
@Composable
internal fun DrawnLand(place: OurDrawing, horizon: Float, tone: SkyTone, time: FloatState, view: SceneCamera, modifier: Modifier = Modifier) {
    val drawing = LocalDrawings.current[place] ?: error("The drawing '${place.id}' is drawn before it was read: the adhan scene must stand on the home picture until it is downloaded")
    val shapes = remember(drawing) { DrawnShapes(drawing) }
    val arcade = remember(drawing) { if (place == OurDrawing.Courtyard) Arcade(drawing) else null }
    val call = LocalCallShare.current
    val flying = call != null && tone.lit > DAY_FROM
    val seconds = rememberSceneSeconds(flying && !LocalSystemReducesMotion.current)
    Canvas(modifier.fillMaxSize()) {
        when (place) {
            OurDrawing.Town -> escarpment(tone, size.height * (horizon + .04f), size.height * .17f)
            OurDrawing.Coast -> escarpment(tone, size.height * (horizon + .09f), size.height * .12f, mirrored = true)
            OurDrawing.Valley -> escarpment(tone, size.height * horizon, size.height * .24f)
            OurDrawing.Courtyard -> escarpment(tone, size.height * (horizon + .035f), size.height * .11f)
        }
        val unit = size.width / drawing.width
        val pan = view.position() * WaterSurface.COAST_TRAVEL
        val day = ((tone.lit - DAY_FROM) / (1f - DAY_FROM)).coerceIn(0f, 1f)
        val dark = ((DARK_FROM - tone.lit) / DARK_FROM).coerceIn(0f, 1f)
        // During the call the windows light from a few to as many as at night; the share is read here, in the drawing, so the call composes nothing.
        val asked = (if (call == null) WINDOWS_AT_NIGHT else CALL_FROM + (WINDOWS_AT_NIGHT - CALL_FROM) * call.floatValue) * dark
        withTransform({ translate(0f, size.height * horizon); scale(unit, unit, Offset.Zero) }) {
            drawing.layers.forEachIndexed { index, layer ->
                // The far ridge stays put. Nearer houses cross it faster than the hillside.
                val shift = pan * layer.tone.coerceIn(0f, 1f)
                translate(left = shift) {
                    val color = layerColor(tone, layer.tone)
                    // A little light catches the roofs and the underside of an arch. Fade to the exact
                    // ground color below the village, where the prayer line is measured.
                    val distance = (1f - layer.tone).coerceIn(0f, 1f)
                    val rim = mixed(color, tone.horizon, .07f + .18f * distance)
                    val wall = Brush.verticalGradient(listOf(rim, color), -24f, 44f)
                    if (layer.arches.isNotEmpty()) arcade?.paving(this, tone, 1f - day)
                    drawPath(shapes.grounds[index], wall)
                    drawPath(shapes.solid[index], wall)
                    if (day > 0f) {
                        drawPath(shapes.shadows[index], Color.Black.copy(alpha = SHADOW_ALPHA * day))
                        drawPath(shapes.edges[index], Color.White.copy(alpha = EDGE_ALPHA * day))
                    }
                    drawWindows(layer, asked)
                }
                if (index == shapes.water?.after) {
                    drawWater(shapes, tone, asked, day)
                    val sea = Size(drawing.width, (size.height * (1f - horizon)) / unit)
                    view.water?.draw(this, shapes.water.y, tone.body, sea)
                    drawSailboat(tone, shapes.water.y, time.floatValue)
                }
            }
            translate(left = pan) {
                arcade?.lanterns(this, tone, 1f - day)
                if (day < 1f) drawing.lamps.forEach { (x, y, r) -> drawLight(Offset(x, y), r, 1f - day) }
            }
            if (flying) drawDoves(drawing.doves, seconds.floatValue, layerColor(tone, FOREGROUND_TONE), day)
        }
    }
}

// Each window lights once the share asked for passes its order; a dark one is a little darker than its wall.
private fun DrawScope.drawWindows(layer: DrawingLayer, lit: Float) {
    layer.windows.forEach { (x, y, w, h, order) ->
        if (order < lit) {
            val center = Offset(x + w / 2, y + h / 2)
            drawCircle(Brush.radialGradient(listOf(WINDOW_GLOW.copy(alpha = GLOW_ALPHA), WINDOW_GLOW.copy(alpha = 0f)), center, w * GLOW_REACH), w * GLOW_REACH, center)
            val lamp = mixed(WINDOW_LIT, LAMP, order)
            drawRoundRect(lamp, Offset(x, y), Size(w, h), CornerRadius(w * WINDOW_ROUND))
            if (w >= 2.5f) {
                drawLine(LAMP, Offset(x, y + h), Offset(x + w, y + h), .48f, alpha = .78f)
                drawRect(Brush.verticalGradient(listOf(lamp.copy(alpha = .17f), lamp.copy(alpha = 0f)), y + h, y + h * 2f),
                    Offset(x, y + h), Size(w, h))
            }
        } else {
            drawRoundRect(Color.Black.copy(alpha = WINDOW_DARK_ALPHA), Offset(x, y), Size(w, h), CornerRadius(w * WINDOW_ROUND))
        }
    }
}

// The sea: the sky's color a little sunk toward the near land; under each lit window and lamp a few short strokes of its light, fainter the further down, and by day pale glints.
private fun DrawScope.drawWater(shapes: DrawnShapes, tone: SkyTone, lit: Float, day: Float) {
    val water = shapes.water ?: return
    val sea = mixed(mixed(tone.top, tone.horizon, SEA_SKY), tone.nearLand, SEA_LAND)
    val wash = Brush.verticalGradient(listOf(mixed(sea, tone.horizon, .34f), sea, mixed(sea, tone.nearLand, .55f)), water.y, water.y + 55f)
    drawRect(wash, Offset(-WATER_MARGIN, water.y), Size(shapes.width + 2 * WATER_MARGIN, GROUND_FOOT - water.y))
    water.windows.forEach { (x, w, order) ->
        if (order < lit) repeat(REFLECTION_STROKES) { k -> drawRect(WINDOW_LIT.copy(alpha = REFLECTION_ALPHA * (1f - k / REFLECTION_STROKES.toFloat())), Offset(x - k * 0.15f, water.y + 1f + k * REFLECTION_STEP), Size(w * (1.2f - 0.25f * k), REFLECTION_HEIGHT)) }
    }
    if (day < 1f) water.lamps.forEach { x ->
        repeat(LAMP_STROKES) { k -> drawRect(LAMP.copy(alpha = (1f - day) * REFLECTION_ALPHA * (1f - k / LAMP_STROKES.toFloat())), Offset(x - 1.8f, water.y + 1f + k * REFLECTION_STEP), Size(3.6f, REFLECTION_HEIGHT)) }
    }
    water.glints.forEach { (x, y, w) ->
        val depth = (y - water.y) / 44f
        drawRect(tone.body.copy(alpha = (.16f + .84f * day) * GLINT_ALPHA * (1f - .62f * depth)),
            Offset(x, y), Size(w * (.52f + depth), REFLECTION_HEIGHT * (.46f + depth)))
    }
}

// A lamp: a small warm core in a soft halo, as strong as [strength].
private fun DrawScope.drawLight(center: Offset, radius: Float, strength: Float) {
    drawCircle(Brush.radialGradient(listOf(LAMP_GLOW.copy(alpha = 0.5f * strength), LAMP_GLOW.copy(alpha = 0f)), center, radius * LAMP_REACH), radius * LAMP_REACH, center)
    drawCircle(LAMP.copy(alpha = strength), radius, center)
}

/**
 * The color of a layer of [layerTone]: from the far land (0) to the near land (1), and beyond 1 the near land toward black. The farther a layer, the more of the horizon's color it takes, as
 * distance does, so the layers stand apart by day as on the design boards, where the far and the near land of the hour alone are too close.
 */
internal fun layerColor(tone: SkyTone, layerTone: Float): Color =
    if (layerTone <= 1f) mixed(mixed(tone.farLand, tone.nearLand, layerTone), tone.horizon, HAZE * (1f - layerTone)) else mixed(tone.nearLand, Color.Black, layerTone - 1f)

// The ground is filled down to here, in units under the horizon: below the foot of any screen, which clips it.
internal const val GROUND_FOOT = 400f

// How much of the horizon's color the farthest layer takes.
private const val HAZE = 0.35f

// The nearest layer, darkest: the color of the doves against the sky (the drawing scripts of Quran_Assets write the same tone).
internal const val FOREGROUND_TONE = 1.3f

// From this light of the sky the walls take the light of the day; under the other the windows begin to light, and at night this share of them burns.
private const val DAY_FROM = 0.7f
private const val DARK_FROM = 0.85f
private const val WINDOWS_AT_NIGHT = 0.8f

// The share of the windows that burns as a call begins in the dark: a sleeping place with a few lamps.
private const val CALL_FROM = 0.08f

private const val SHADOW_ALPHA = 0.06f
private const val EDGE_ALPHA = 0.18f
private const val WINDOW_ROUND = 0.3f
private const val WINDOW_DARK_ALPHA = 0.24f
private const val GLOW_REACH = 1.6f
private const val GLOW_ALPHA = 0.3f
private const val LAMP_REACH = 4f

// The sea: how far its color goes from the top of the sky to the horizon, then toward the near land; its reflections in units of the sheet.
private const val SEA_SKY = 0.5f
private const val SEA_LAND = 0.2f
private const val WATER_MARGIN = 10f
private const val REFLECTION_STROKES = 3
private const val LAMP_STROKES = 6
private const val REFLECTION_STEP = 4f
private const val REFLECTION_HEIGHT = 0.8f
private const val REFLECTION_ALPHA = 0.65f
private const val GLINT_ALPHA = 0.55f

private val WINDOW_LIT = Color(0xFFFFD08A)
private val WINDOW_GLOW = Color(0xFFFFC370)
private val LAMP = Color(0xFFFFE6B8)
private val LAMP_GLOW = Color(0xFFFFD79A)
