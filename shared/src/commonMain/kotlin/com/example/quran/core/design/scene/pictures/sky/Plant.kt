package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.backdrop.breezeStrengthAt
import com.example.quran.core.design.backdrop.windAt
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.ellipse
import com.example.quran.core.design.scene.pictures.hill
import com.example.quran.core.design.scene.pictures.onSheet
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.pow
import kotlin.math.sin

/** The horizon of the plant as a share of the height. */
internal const val PLANT_HORIZON = 0.76f
private const val PLANT_SHEET_HORIZON = PLANT_HORIZON * SHEET_HEIGHT

private val PLANT_PATH = BodyPath(base = PLANT_HORIZON + 16f / SHEET_HEIGHT, apex = 0.36f, frontBase = 240f / SHEET_HEIGHT)

// The colors of the picture, before the light of the moment lies on them ([SkyTone.shade]).
private val FAR_HILL = Color(150, 172, 122)
private val HILL = Color(112, 150, 88)
private val GROUND = Color(84, 118, 70)
private val SOIL = Color(112, 82, 58)
private val BLADE = Color(98, 138, 74)
private val STEM = Color(78, 108, 58)
private val LEAF_LIGHT = listOf(Color(142, 192, 106), Color(120, 172, 92))
private val LEAF_DARK = listOf(Color(70, 118, 68), Color(54, 102, 62))
private val VEIN = Color(226, 240, 196)
private val SHADED = Color(28, 56, 30)

// The tallest sprig reaches 164 units over the soil (leaf tips a little higher); the prayer line stands on the ground.
internal val PLANT_GROUND = skyGround(
    PLANT_HORIZON,
    underPrayerLine = { tone -> tone.shade(GROUND) },
    subject = { tone -> tone.shade(LEAF_DARK[0]) },
    subjectTop = 165f / SHEET_HEIGHT,
)

// The mound at the sun's side is higher than the foot of the path, so the sun is half behind it a little further up its path.
internal val PLANT_SCENE = SkyScene(PLANT_HORIZON, PLANT_PATH, PLANT_GROUND, land = { tone, _, time, swaying -> PlantLand(tone, time, swaying) }, cutShare = 0.028f)

// One sprig of the plant: where its stem stands (x and the foot y), how tall it is, how many leaves, the length of the lowest leaf, the phase of its curve, its depth (1 near, less far: the far
// ones are darker), how far it leans at the top and how it sways with the wind.
private class Sprig(val x: Float, val foot: Float, val height: Float, val leaves: Int, val leaf: Float, val phase: Float, val depth: Float, val lean: Float)

// Two small sprigs behind, the tall one in front.
private val SPRIGS = listOf(
    Sprig(84f, 345f, 112f, 6, 30f, 1.7f, 0.8f, -34f),
    Sprig(100f, 345f, 96f, 5, 27f, 0.6f, 0.75f, 36f),
    Sprig(92f, 343f, 164f, 10, 44f, 0f, 1f, 0f),
)

/**
 * The land of the picture "Plant": three hills, a mound of soil and a plant of three sprigs with leaves whose two halves are two greens, with the veins in a light line. In a breeze
 * ([swaying]) the stems bend with the wind, the tips more than the feet.
 */
@Composable
internal fun PlantLand(tone: SkyTone, time: FloatState, swaying: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val seconds = if (swaying) time.floatValue else 0f
        val wind = if (swaying) windAt(seconds) * breezeStrengthAt(seconds) else 0f
        onSheet(PLANT_HORIZON, PLANT_SHEET_HORIZON) { bottom -> drawPlant(tone, bottom, wind) }
    }
}

private fun DrawScope.drawPlant(tone: SkyTone, bottom: Float, wind: Float) {
    hillside(hill(bottom, 304f, Offset(60f, 288f), Offset(120f, 298f), rightY = 292f), tone.shade(FAR_HILL), tone)
    hillside(hill(bottom, 346f, Offset(50f, 332f), Offset(100f, 340f), rightY = 334f), tone.shade(HILL), tone)
    hillside(hill(bottom, 364f, Offset(90f, 350f), Offset(180f, 366f)), tone.shade(GROUND), tone)
    ellipse(Color(20, 30, 18).copy(alpha = 0.2f), Offset(92f, 346f), 36f, 4.5f)
    ellipse(tone.shade(SOIL), Offset(92f, 343f), 29f, 6f)
    drawTuft(tone.shade(BLADE), 36f, 348f, 1f)
    drawTuft(tone.shade(BLADE), 150f, 346f, -1f)
    drawTuft(tone.shade(BLADE), 164f, 336f, 1f)
    SPRIGS.forEach { drawSprig(it, tone, wind) }
}

// A tuft of three blades of grass standing on [y], leaning to one side for a positive [side] and to the other for a negative one.
private fun DrawScope.drawTuft(color: Color, x: Float, y: Float, side: Float) {
    drawPath(Path().apply {
        moveTo(x - 3f * side, y); lineTo(x - 7f * side, y - 15f); lineTo(x, y); close()
        moveTo(x - side, y); lineTo(x + side, y - 21f); lineTo(x + 3f * side, y); close()
        moveTo(x + side, y); lineTo(x + 8f * side, y - 13f); lineTo(x + 4f * side, y); close()
    }, color)
}

// A sprig: the stem is a curve of 25 points, the leaves stand on it from low to high, shorter and more upright toward the top, on alternate sides, and three leaves close the tip. The wind bends the
// stem more the higher the point.
private fun DrawScope.drawSprig(sprig: Sprig, tone: SkyTone, wind: Float) {
    fun shaded(color: Color) = mixed(tone.shade(color), SHADED, (1f - sprig.depth) * 0.8f)
    fun stemX(u: Float) = sprig.x + sprig.lean * u.pow(1.3f) + 6f * sprig.depth * sin(u * 5.2f + sprig.phase) + wind * BEND_UNITS * u.pow(1.5f)
    fun stemY(u: Float) = sprig.foot - sprig.height * u
    val steps = 24
    drawPath(Path().apply { for (i in 0..steps) { val u = i / steps.toFloat(); if (i == 0) moveTo(stemX(u), stemY(u)) else lineTo(stemX(u), stemY(u)) } }, shaded(STEM), style = Stroke(1.4f + 2.2f * sprig.depth, cap = StrokeCap.Round, join = StrokeJoin.Round))
    fun leaf(u: Float, degrees: Float, length: Float, mirrored: Boolean, kind: Int) {
        withTransform({ translate(stemX(u), stemY(u)); if (mirrored) scale(-1f, 1f, Offset.Zero); rotate(degrees + wind * u * 3f, Offset.Zero) }) {
            drawPath(Path().apply { moveTo(0f, 0f); cubicTo(0.22f * length, -0.3f * length, 0.66f * length, -0.28f * length, length, 0f); close() }, shaded(LEAF_LIGHT[kind]))
            drawPath(Path().apply { moveTo(0f, 0f); cubicTo(0.22f * length, 0.26f * length, 0.66f * length, 0.24f * length, length, 0f); close() }, shaded(LEAF_DARK[kind]))
            val vein = shaded(VEIN)
            drawLine(vein, Offset.Zero, Offset(.92f * length, 0f), .58f, alpha = .58f)
            if (length > 15f) for (i in 1..3) {
                val at = Offset(i * .18f * length, 0f)
                drawLine(vein, at, at + Offset(.16f, -.13f) * length, .32f, alpha = .45f)
                drawLine(vein, at, at + Offset(.16f, .12f) * length, .32f, alpha = .25f)
            }
        }
    }
    for (i in 0 until sprig.leaves) {
        val along = if (sprig.leaves > 1) i / (sprig.leaves - 1f) else 0f
        leaf(0.14f + 0.72f * along, -(90f - (74f - 44f * along)), sprig.leaf * (1f - 0.6f * along), mirrored = i % 2 == 0, kind = i % 2)
    }
    leaf(1f, -90f, 0.4f * sprig.leaf, mirrored = false, kind = 0)
    leaf(1f, -62f, 0.34f * sprig.leaf, mirrored = false, kind = 1)
    leaf(1f, -62f, 0.34f * sprig.leaf, mirrored = true, kind = 1)
}

// How far the top of a stem is blown to the side by the strongest wind, in units of the sheet.
private const val BEND_UNITS = 5f
