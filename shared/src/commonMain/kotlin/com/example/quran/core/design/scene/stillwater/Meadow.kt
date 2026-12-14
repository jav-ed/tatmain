package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.motion.canvas.Parallax
import kotlin.math.*
import com.example.quran.core.design.motion.canvas.breeze
import com.example.quran.core.design.motion.canvas.cacheStrip
import com.example.quran.core.design.motion.canvas.CanvasStrip
import com.example.quran.core.design.motion.canvas.LightMarks

/** Stems share a breeze. Each flower grows at its own angle and closes after sunset. */
internal class Meadow(private val w: Float, private val h: Float) {
    private val unit = minOf(w,h)/400
    private val blades = List(8) { Path() }
    private val stems = List(8) { Path() }
    private val shadeBlades = Path()
    private val flower = Path().apply {
        // One closed five-petal silhouette. Sway and openness transform the whole flower.
        for (i in 0..50) {
            val t = 2f * PI.toFloat() * i / 50
            val radius = 1.28f + .42f * sin(5 * t)
            if (i == 0) moveTo(radius, 0f) else lineTo(radius * cos(t), radius * sin(t))
        }
        close()
    }
    private val random = Lcg(11426)
    private class Reed(rng: Lcg) {
        val x = rng.between(-.15f,1.15f)
        val length = rng.between(22f, 120f)
        val bend = rng.between(-18f,18f)
        val phase = rng.between(0f,6.28f)
        val radius = rng.between(1.2f,3.8f)
    }
    private val reeds = List(if (minOf(w, h) < 280f) 68 else 168) { Reed(random) }
    private val motes = List(22) { Reed(random) }
    // Eight depth bands share their shaders for the life of a palette.
    private var shadedFor: Light? = null
    private var gradients = emptyList<Brush>()

    private fun shade(light: Light) {
        if (light === shadedFor) return
        gradients = List(8) { i ->
            val base = h - .18f*h * (i / 7f) + 10*unit
            Brush.verticalGradient(listOf(light.blade, light.ink), startY=base-56*unit, endY=base)
        }
        shadedFor = light
    }

    private val fireflies = LightMarks()
    private var lastPan = 0f
    private var restingFrames = 0
    private var plants = emptyList<CanvasStrip>()

    private fun DrawScope.edges(light: Light, seconds: Float) {
        for ((i, reed) in reeds.withIndex()) {
            if (reed.x !in 0f..1f || reed.x in 0.09f..0.91f) continue
            val x = reed.x * w
            val length = reed.length * .65f * unit
            val end = Offset(x + unit * (reed.bend * .32f + 2f * breeze(seconds, reed.x, reed.phase)), .81f * h - length)
            val root = Offset(x, (.89f + .035f * sin(reed.phase)) * h)
            val stem = Path().apply {
                moveTo(root.x, root.y)
                quadraticTo(x, end.y + .32f * length, end.x, end.y)
                quadraticTo(x + 4f * unit, end.y + .45f * length, x + 2f * unit, root.y)
                close()
            }
            val shade = Brush.verticalGradient(listOf(light.blade, light.ink), end.y, root.y)
            drawPath(stem, shade)
            if (i % 3 == 0 && end.y < h * .78f) {
                val r = reed.radius * unit
                withTransform({ translate(end.x, end.y); scale(r, r, Offset.Zero) }) {
                    drawPath(flower, light.bloom, alpha = .82f)
                }
                drawCircle(light.sun, .42f * r, end, alpha = .88f)
            }
        }
    }

    fun draw(scope: DrawScope, light: Light, seconds: Float, camera: Parallax, rain: Float, quiet: Boolean) = with(scope) {
        val bank = h*.80f
        drawRect(Brush.verticalGradient(listOf(light.ink.copy(alpha=0f), light.ink),
            startY=bank, endY=h),Offset(0f,bank),Size(w,h-bank))
        // Home reserves the center and the lower corners for the prayer line and navigation.
        // Fireflies there are a separate movement choice.
        if (quiet) {
            edges(light, seconds)
            return@with
        }
        if (light !== shadedFor || lastPan != camera.position) {
            shade(light)
            lastPan = camera.position
            restingFrames = 0
            plants = emptyList()
        }
        // Keep a live drawing while dragging or changing the light. Once settled, the two
        // groups pivot near their roots and the glow of the fireflies remains independent.
        if (restingFrames < 3) {
            restingFrames++
            drawPlants(light, camera, rain, null)
        } else {
            if (plants.isEmpty()) {
                val split = .5f + camera.shift(58f) / w
                val top = .80f - 121f * unit / h
                plants = List(2) { group ->
                    val left = if (group == 0) 0f else split - .10f
                    val right = if (group == 0) split + .10f else 1f
                    cacheStrip(top, left = left, right = right) { drawPlants(light, camera, rain, group) }
                }
            }
            for ((group, strip) in plants.withIndex()) {
                val x = .25f + group * .5f
                val sway = (1.55f + rain * 2.4f) * breeze(seconds, x)
                rotate(sway, Offset(w * x, h * .88f)) { strip.draw(this) }
            }
        }
        if (light.day == 1f || rain == 1f) return@with
        for (fly in motes) {
            val t = fly.phase+seconds*.6f
            val at = Offset(fly.x*w + unit*14*sin(t), h*.9f - unit*(fly.length + 10*cos(t*1.35f)))
            val alpha = (.58f+.4f*sin(t*3))*(1-light.day)*(1-rain)
            if (alpha < .04f) continue
            fireflies.line(at.x, at.y, unit * .025f, alpha, near = true)
            fireflies.line(at.x, at.y, unit * .025f, alpha, near = false)
        }
        fireflies.flush(this, light.glow, 8f * unit, 2.56f * unit, thinOpacity = .14f)
    }

    private fun DrawScope.drawPlants(light: Light, camera: Parallax, rain: Float, group: Int?) {
        val open = 1 - .66f * light.night
        blades.forEach { it.rewind() }
        stems.forEach { it.rewind() }
        shadeBlades.rewind()
        for ((i, reed) in reeds.withIndex()) {
            if (group != null && (reed.x < .5f) != (group == 0)) continue
            val x = reed.x*w + camera.shift(58f)
            if (x < -34*unit || x > w+34*unit) continue
            val distance = (abs(reed.x - .53f) * 2f).coerceAtMost(1f)
            val edge = distance.pow(2.4f)
            val root = h - .18f*h * edge + 10*unit
            val height = unit * reed.length * (.26f + .68f*distance)
            val y = root-height
            val bend = unit * (reed.bend + (4f+rain*6f) * breeze(0f, reed.x, reed.phase))
            val top = Offset(x+bend,y)
            val band = (edge * 7).roundToInt()
            val leaf = i%4 == 0
            val stem = when {
                leaf -> stems[band]
                i%3 == 0 -> blades[band]
                else -> shadeBlades
            }
            stem.moveTo(x,root)
            stem.quadraticTo(x, y + .32f*height, top.x,y)
            if (leaf) {
                val r = reed.radius * unit
                withTransform({
                    translate(top.x,top.y)
                    rotate(13f * breeze(0f, reed.x, reed.phase) + reed.bend, Offset.Zero)
                    scale(r, r * open, Offset.Zero)
                }) {
                    drawPath(flower, light.bloom)
                }
                drawCircle(light.sun.copy(alpha=.86f),r*.48f,top)
            } else {
                stem.quadraticTo(x+unit*5, y+.55f*height, x+unit*2.7f,root)
                stem.close()
            }
        }
        drawPath(shadeBlades, light.ink)
        for (i in blades.indices) {
            drawPath(blades[i], gradients[i])
            drawPath(stems[i], gradients[i], style = Stroke(1.05f * unit))
        }
    }
}
