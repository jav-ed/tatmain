package com.example.quran.feature.prayer.adhan.player.scene.web

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The per-frame JavaScript of Tatmain_Web's Al-Aqsa scene, ported line by line: the crop and hoist of
 * Landscapes/Aqsa/scene.ts update(), the olive anchor of olives.ts place(), the cloth of flag.ts update() and
 * Three.js's BufferGeometry.computeVertexNormals(). Everything a shader does stays the website's text.
 * Math is done in Double and stored as Float, as JavaScript numbers land in Float32Arrays and uniforms.
 * AqsaClothTest (jvmTest) holds the port to frames the website's own code made.
 */
internal class AqsaCloth(private val twilight: Boolean, paintingW: Int, paintingH: Int, private val clothIndex: IntArray) {
    private val ratio = paintingW.toDouble() / paintingH
    private val portrait = ratio < 1

    val crop = FloatArray(4)
    val hoist = FloatArray(4)
    val anchor = FloatArray(4)
    val position = FloatArray(VERTICES * 3)
    val normal = FloatArray(VERTICES * 3)

    init {
        check(clothIndex.all { it in 0 until VERTICES }) { "The Al-Aqsa cloth index points past its $VERTICES points" }
    }

    /** The uniforms the three meshes read; `wind` is the same clock as `seconds` (scene.ts passes one object). */
    fun uniforms(seconds: Float): Map<String, FloatArray> = mapOf(
        "crop" to crop, "hoist" to hoist, "anchor" to anchor,
        "blue" to floatArrayOf(if (twilight) 1f else 0f),
        "vertical" to floatArrayOf(if (portrait) 1f else 0f),
        "ratio" to floatArrayOf(ratio.toFloat()),
        "wind" to floatArrayOf(seconds),
    )

    /**
     * scene.ts update() with lowFlag false (display.ts never passes a low flag). [ownHoist] replaces the website's
     * pole and cloth placement where an app screen keeps its own room for the flag (FlagLayout).
     */
    fun update(time: Double, width: Int, height: Int, ownHoist: FloatArray? = null) {
        val aspect = width.toDouble() / height
        place()
        val h = max(if (portrait) 1.0 else .76, aspect / ratio)
        val w = h * ratio / aspect
        val horizon = if (portrait) 0.715 else 0.63
        // Keep the bottom of the olive grove in frame on tablets. Extend only sky.
        val top = max(1 - h, horizon - h * (if (portrait) 0.685 else if (twilight) .628 else 0.58))
        set(crop, (1 - w) * (if (twilight && !portrait) .27 else .5), top, w, h)
        if (ownHoist != null) {
            ownHoist.copyInto(hoist)
        } else {
            val size = if (portrait) min(0.255 * aspect, 0.148) else min(0.14 * aspect, 0.24)
            set(hoist, if (portrait) 0.046 else if (twilight) .072 else 0.059, if (portrait) 0.158 else if (twilight) .265 else 0.215, size / aspect, size)
        }
        cloth(time)
        normals()
    }

    private fun place() {
        when {
            twilight && portrait -> set(anchor, .998, .824, -.111, -.024)
            twilight -> set(anchor, .993, .891, -.052, -.026)
            portrait -> set(anchor, .998, .617, -.086, -.035)
            else -> set(anchor, .974, .363, -.067, -.024)
        }
    }

    // flag.ts update(): each strip begins on the pole and integrates its changing tangent in 3D.
    private fun cloth(s: Double) {
        val wind = 2.95 * s + .63 * sin(.83 * s) + .22 * sin(1.37 * s)
        val gust = .5 + .31 * sin(.91 * s - .65) + .19 * sin(1.73 * s + .21)
        for (j in 0..DOWN) {
            val v = j.toDouble() / DOWN
            var x = .012
            var z = 0.0
            for (i in 0..ACROSS) {
                val u = i.toDouble() / ACROSS
                val roll = 9.35 * u - wind + 1.12 * v + .42 * sin(4.6 * u - 1.6 * s - 2.8 * v)
                val ripple = 18.1 * u - 1.76 * wind - 1.1 * v
                val corner = u * u * u
                val seam = sin(29.0 * u - 2.1 * wind + 5.1 * v)
                // Tension lines radiate from the top and bottom ties.
                val crease = sin(27 * u - 13 * v + 1.5 * sin(6 * u - 1.6 * s) - .55 * wind)
                val angle = (.47 + .29 * u + .19 * gust) * cos(roll) + .29 * cos(ripple) +
                    (.08 + .10 * corner) * seam + .1 * sin(6.7 * v + 1.6 * u - 1.25 * s) +
                    .105 * crease + .08 * sin(41 * u + 17 * v + 2.3 * sin(7 * u - 1.75 * s) - wind) +
                    .105 * sin(21 * u + 9 * v - .42 * wind) * (1 - u)
                if (i != 0) {
                    x += (2.0 / ACROSS) * cos(angle)
                    z += (2.0 / ACROSS) * sin(angle)
                }
                // Wind lifts the trailing edge after it reaches the pinned corners.
                val sag = u * (.24 - .17 * gust) + .079 * sin(PI * u)
                val lift = (.036 + .048 * gust) * sin(roll - .68) + .026 * sin(ripple) +
                    corner * (.041 * sin(3.9 * v - 4.1 * s) + .01 * seam)
                val y = v + sag + u * lift + u * .025 * (.5 - v) * sin(roll)
                val pleat = sin(42 * v - 18 * u + 1.4 * sin(8 * u - 1.5 * s)) + .7 * sin(57 * v + 13 * u - wind)
                val k = (j * (ACROSS + 1) + i) * 3
                position[k] = x.toFloat()
                position[k + 1] = y.toFloat()
                position[k + 2] = (z + .004 * pleat * sin(PI * u)).toFloat()
            }
        }
    }

    // Three.js computeVertexNormals(): face normals summed per vertex (each sum rounded to Float as its
    // Float32Array does), then normalizeNormals().
    private fun normals() {
        normal.fill(0f)
        for (t in clothIndex.indices step 3) {
            val a = clothIndex[t] * 3
            val b = clothIndex[t + 1] * 3
            val c = clothIndex[t + 2] * 3
            val cbx = position[c] - position[b].toDouble()
            val cby = position[c + 1] - position[b + 1].toDouble()
            val cbz = position[c + 2] - position[b + 2].toDouble()
            val abx = position[a] - position[b].toDouble()
            val aby = position[a + 1] - position[b + 1].toDouble()
            val abz = position[a + 2] - position[b + 2].toDouble()
            val nx = cby * abz - cbz * aby
            val ny = cbz * abx - cbx * abz
            val nz = cbx * aby - cby * abx
            add(a, nx, ny, nz)
            add(b, nx, ny, nz)
            add(c, nx, ny, nz)
        }
        for (k in normal.indices step 3) {
            val x = normal[k].toDouble()
            val y = normal[k + 1].toDouble()
            val z = normal[k + 2].toDouble()
            val length = sqrt(x * x + y * y + z * z)
            val scale = 1 / (if (length == 0.0) 1.0 else length)
            normal[k] = (x * scale).toFloat()
            normal[k + 1] = (y * scale).toFloat()
            normal[k + 2] = (z * scale).toFloat()
        }
    }

    private fun add(at: Int, x: Double, y: Double, z: Double) {
        normal[at] = (normal[at] + x).toFloat()
        normal[at + 1] = (normal[at + 1] + y).toFloat()
        normal[at + 2] = (normal[at + 2] + z).toFloat()
    }

    companion object {
        // flag.ts: PlaneGeometry(2, 1, across, down).
        const val ACROSS = 120
        const val DOWN = 52
        const val VERTICES = (ACROSS + 1) * (DOWN + 1)
    }
}

private fun set(target: FloatArray, a: Double, b: Double, c: Double, d: Double) {
    target[0] = a.toFloat()
    target[1] = b.toFloat()
    target[2] = c.toFloat()
    target[3] = d.toFloat()
}
