package com.example.quran.core.design.scene.light

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.time.smoothStep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// A star of the turning sky: its angle and its distance (a share of the height) from the point the sky turns around, and a weight for its size and its light.
private class TurningStar(val angle: Float, val distance: Float, val weight: Float)

// Three small constellations: where each stands (angle and distance as for a star) and the points of its lines, in units of the sheet from that place.
private class Constellation(val angle: Float, val distance: Float, val points: List<Pair<Float, Float>>)

// The same stars every time (a fixed seed), so the sky is the same on every device and at every hour of the same minute.
private val FIELD: List<TurningStar> by lazy {
    val random = Lcg(11)
    List(STAR_COUNT) { TurningStar(random.next() * 2f * PI.toFloat(), 0.1f + random.next() * 1.15f, random.next()) }
}

private val CONSTELLATIONS = listOf(
    Constellation(0.9f, 0.55f, listOf(0f to 0f, 14f to -9f, 27f to -3f, 38f to -16f, 50f to -12f)),
    Constellation(2.4f, 0.8f, listOf(0f to 0f, -12f to 10f, -8f to 26f, 6f to 34f)),
    Constellation(4.1f, 0.42f, listOf(0f to 0f, 16f to 6f, 22f to -8f, 36f to -6f)),
)

/**
 * The stars of the turning sky: a field of stars and three constellations that turn once a day (15 degrees an hour) around a point above the screen, so the night sky is seen to move when
 * the hour is tried more than at a glance. [stars] is how much of the night shows, [dayShare] how far the wall clock has come from midnight to midnight, [horizonY] where the land begins
 * (no star shows below it) and [wordsBottom] where the date ends, a share of the height: a star under the words is a quarter as bright, so a point of light is never taken for a mark of a letter.
 */
internal fun DrawScope.drawTurningStars(stars: Float, dayShare: Float, horizonY: Float, wordsBottom: Float, seconds: Float) {
    if (stars < FIRST_NIGHT) return
    val unit = size.width / SHEET_WIDTH
    val turn = dayShare * 2f * PI.toFloat()
    val pivot = Offset(size.width * PIVOT_X, size.height * PIVOT_Y)
    val wordsTop = size.height * WORDS_TOP
    val wordsFoot = size.height * max(wordsBottom, WORDS_FOOT)
    val edge = size.height * WORDS_EDGE
    // 1 outside the band of the date, a quarter inside it, eased at the edges.
    fun quiet(y: Float): Float {
        val inside = smoothStep((y - wordsTop) / edge) * (1f - smoothStep((y - wordsFoot) / edge))
        return 1f - WORDS_DIMMING * inside
    }
    FIELD.forEachIndexed { index, star ->
        val at = pivot + Offset(cos(star.angle + turn), sin(star.angle + turn)) * (star.distance * size.height)
        if (at.x < -3f * unit || at.x > size.width + 3f * unit || at.y < -3f * unit || at.y > horizonY + 6f * unit) return@forEachIndexed
        val twinkle = 0.8f + 0.2f * sin(seconds * 1.43f + index)
        val alpha = ((0.3f + 0.65f * star.weight) * stars * twinkle * quiet(at.y)).coerceIn(0f, 1f)
        drawCircle(STAR_COLOR.copy(alpha = alpha), unit * (0.5f + star.weight * 1.1f), at)
    }
    val cosTurn = cos(turn)
    val sinTurn = sin(turn)
    CONSTELLATIONS.forEach { constellation ->
        val base = pivot + Offset(cos(constellation.angle + turn), sin(constellation.angle + turn)) * (constellation.distance * size.height)
        // The shape turns with the sky: its points are turned by the same angle around its first point.
        val points = constellation.points.map { (x, y) -> Offset(base.x + (x * cosTurn - y * sinTurn) * unit, base.y + (x * sinTurn + y * cosTurn) * unit) }
        val path = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        drawPath(path, STAR_COLOR.copy(alpha = (0.2f * stars * quiet(base.y)).coerceIn(0f, 1f)), style = Stroke(0.6f * unit))
        points.forEach { drawCircle(STAR_COLOR.copy(alpha = (0.8f * stars * quiet(it.y)).coerceIn(0f, 1f)), 1.5f * unit, it) }
    }
}

private const val STAR_COUNT = 210

// The sky turns around a point above the right of the screen.
private const val PIVOT_X = 0.8f
private const val PIVOT_Y = -0.14f

// The band of the date as shares of the height: from under the status bar to at least the foot of the date of a phone with a normal text size, with a soft edge.
private const val WORDS_TOP = 0.10f
private const val WORDS_FOOT = 0.32f
private const val WORDS_EDGE = 0.03f
private const val WORDS_DIMMING = 0.75f
