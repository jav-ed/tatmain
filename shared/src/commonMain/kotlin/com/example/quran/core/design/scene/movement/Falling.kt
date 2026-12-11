package com.example.quran.core.design.scene.movement

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.light.SHEET_WIDTH
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.pow
import kotlin.math.sin

// Everything here is the same on every device (a fixed seed) and is drawn in the units of the sheet: across by the width of the screen, down by its height, so a thing falls the whole height.

// A leaf: where it falls (x), how fast, where in its fall it starts, how wide it sways and how fast, how it is turned and how fast it turns, how big it is and which of the three colors.
private class Leaf(val x: Float, val speed: Float, val start: Float, val sway: Float, val swayRate: Float, val turn: Float, val spin: Float, val size: Float, val color: Int)

private val LEAVES: List<Leaf> by lazy {
    val random = Lcg(5)
    List(16) { index -> Leaf(random.next() * 180f, random.between(14f, 30f), random.next() * 600f, random.between(6f, 15f), random.between(0.5f, 1.4f), random.next() * 360f, random.between(40f, 130f), random.between(0.8f, 1.5f), index % 3) }
}

private val LEAF_COLORS = listOf(Color(201, 162, 75), Color(150, 170, 80), Color(190, 120, 60))
private val LEAF_VEIN = Color(40, 30, 10)

// A drop of rain: where it falls, how fast, where in its fall it starts and how long it is.
private class Drop(val x: Float, val speed: Float, val start: Float, val length: Float)

private val DROPS: List<Drop> by lazy {
    val random = Lcg(6)
    List(60) { Drop(random.next() * 180f, random.between(170f, 260f), random.next() * 600f, random.between(7f, 13f)) }
}

// A flake of snow: where it falls, how fast, where it starts, how wide it sways and how fast, and how big it is.
private class Flake(val x: Float, val speed: Float, val start: Float, val sway: Float, val swayRate: Float, val size: Float)

private val FLAKES: List<Flake> by lazy {
    val random = Lcg(8)
    List(55) { Flake(random.next() * 180f, random.between(16f, 42f), random.next() * 600f, random.between(4f, 12f), random.between(0.4f, 1.2f), random.between(0.8f, 2.3f)) }
}

// The place a thing is on its fall at [seconds], in units of the sheet: the height starts at [start] and wraps around once it has passed the screen by [margin].
private fun fallenTo(seconds: Float, speed: Float, start: Float, margin: Float): Float = (seconds * speed + start) % (SHEET_HEIGHT + 2f * margin) - margin

internal fun DrawScope.drawLeaves(tone: SkyTone, wordsBottom: Float, seconds: Float) {
    val unit = size.width / SHEET_WIDTH
    LEAVES.forEach { leaf ->
        val y = fallenTo(seconds, leaf.speed, leaf.start, 20f)
        val fade = movementFade(y / SHEET_HEIGHT, wordsBottom)
        if (fade < MIN_FADE) return@forEach
        val x = leaf.x + leaf.sway * sin(seconds * leaf.swayRate + leaf.start)
        val at = Offset(x * unit, y / SHEET_HEIGHT * size.height)
        withTransform({ translate(at.x, at.y); rotate(leaf.turn + seconds * leaf.spin, Offset.Zero); scale(unit * leaf.size, unit * leaf.size, Offset.Zero) }) {
            val shape = Path().apply { moveTo(-5f, 0f); quadraticTo(0f, -3.2f, 5f, 0f); quadraticTo(0f, 3.2f, -5f, 0f); close() }
            drawPath(shape, tone.shade(LEAF_COLORS[leaf.color]).copy(alpha = 0.92f * fade))
            drawLine(LEAF_VEIN.copy(alpha = 0.3f * fade), Offset(-5f, 0f), Offset(5f, 0f), 0.5f)
        }
    }
}

internal fun DrawScope.drawRain(tone: SkyTone, wordsBottom: Float, seconds: Float) {
    val unit = size.width / SHEET_WIDTH
    val color = mixed(Color(128, 150, 184), Color(200, 215, 240), tone.night)
    DROPS.forEach { drop ->
        val y = fallenTo(seconds, drop.speed, drop.start, 10f)
        val fade = movementFade(y / SHEET_HEIGHT, wordsBottom)
        if (fade < MIN_FADE) return@forEach
        val top = Offset(drop.x * unit, y / SHEET_HEIGHT * size.height)
        drawLine(color.copy(alpha = 0.5f * fade), top, Offset(top.x - 2.2f * unit, top.y + drop.length * unit), 0.8f * unit)
    }
}

internal fun DrawScope.drawSnow(wordsBottom: Float, seconds: Float) {
    val unit = size.width / SHEET_WIDTH
    FLAKES.forEach { flake ->
        val y = fallenTo(seconds, flake.speed, flake.start, 10f)
        val fade = movementFade(y / SHEET_HEIGHT, wordsBottom)
        if (fade < MIN_FADE) return@forEach
        val at = Offset((flake.x + flake.sway * sin(seconds * flake.swayRate + flake.start)) * unit, y / SHEET_HEIGHT * size.height)
        drawCircle(Color.White.copy(alpha = 0.92f * fade), flake.size * unit, at)
        drawCircle(Color(110, 130, 160).copy(alpha = 0.3f * fade), flake.size * unit, at, style = Stroke(0.4f * unit))
    }
}

// A firefly: where it hovers, how fast it drifts across and up and down, and how fast it glows and fades, with a phase of its own.
private class Firefly(val x: Float, val y: Float, val driftX: Float, val driftY: Float, val phase: Float, val glowRate: Float)

private val FIREFLIES: List<Firefly> by lazy {
    val random = Lcg(9)
    List(14) { Firefly(random.next() * 180f, SHEET_HEIGHT * (0.42f + random.next() * 0.46f), random.between(0.3f, 0.8f), random.between(0.25f, 0.75f), random.next() * 6.28f, random.between(0.8f, 2f)) }
}

private val FIREFLY_GLOW = Color(255, 236, 150)
private val FIREFLY_CORE = Color(255, 244, 190)

internal fun DrawScope.drawFireflies(brightness: Float, wordsBottom: Float, seconds: Float) {
    val unit = size.width / SHEET_WIDTH
    FIREFLIES.forEach { fly ->
        val x = fly.x + 14f * sin(seconds * fly.driftX + fly.phase)
        val y = fly.y + 9f * sin(seconds * fly.driftY + fly.phase * 1.3f)
        val fade = movementFade(y / SHEET_HEIGHT, wordsBottom, FIREFLIES_COMING_IN)
        val glow = (0.3f + 0.7f * (0.5f + 0.5f * sin(seconds * fly.glowRate + fly.phase)).pow(2)) * brightness * fade
        if (glow < MIN_FADE) return@forEach
        val at = Offset(x * unit, y / SHEET_HEIGHT * size.height)
        drawCircle(FIREFLY_GLOW.copy(alpha = 0.22f * glow), 5f * unit, at)
        drawCircle(FIREFLY_CORE.copy(alpha = 0.95f * glow), 1.4f * unit, at)
    }
}

// What shows less than this is not drawn.
private const val MIN_FADE = 0.02f
