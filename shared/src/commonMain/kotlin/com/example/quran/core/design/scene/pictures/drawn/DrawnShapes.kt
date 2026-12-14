package com.example.quran.core.design.scene.pictures.drawn

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import com.example.quran.core.scene.drawing.Drawing
import com.example.quran.core.scene.drawing.DrawingLayer
import kotlin.random.Random

/**
 * The shapes of each layer of a [Drawing] as paths, built once for a drawing: everything of a layer is one color, so its ground is one path and all that stands on it another (in one path
 * the ground and a wall wind in opposite ways and cancel where they overlap, which left the sky showing under the houses). The walls' shadow sides (the right third) and their lit top edges
 * are paths of their own, drawn over by day, on the part of the wall that shows. Arches are holes in their layer's ground (even-odd), so the layers behind show through them.
 */
internal class DrawnShapes(drawing: Drawing) {
    val width = drawing.width
    val grounds: List<Path> = drawing.layers.map(::ground)
    val solid: List<Path> = drawing.layers.map(::solid)
    val shadows: List<Path> = drawing.layers.map { layer -> Path().apply { layer.houses.forEach { (x, y, w, h) -> addRect(Rect(x + w * (1f - SHADOW_SIDE), y, x + w, y + h)) } } }
    val edges: List<Path> = drawing.layers.map { layer -> Path().apply { layer.houses.forEach { (x, y, w, _) -> addRect(Rect(x, y, x + w, y + EDGE_HEIGHT)) } } }
    val water: Water? = drawing.water?.let { (y, after) -> Water(y, after.toInt(), drawing, width) }

    private fun ground(layer: DrawingLayer) = Path().apply {
        val (firstX, firstY) = layer.ground.first()
        // Continue a ridge past the frame for the camera, keeping islands clear of either edge.
        val start = if (firstX <= PAN_MARGIN) -PAN_MARGIN else firstX
        moveTo(start, GROUND_FOOT)
        lineTo(start, firstY)
        lineTo(firstX, firstY)
        layer.ground.drop(1).forEach { (x, y) -> lineTo(x, y) }
        val (lastX, lastY) = layer.ground.last()
        val end = if (lastX >= width - PAN_MARGIN) width + PAN_MARGIN else lastX
        lineTo(end, lastY)
        lineTo(end, GROUND_FOOT)
        close()
        if (layer.arches.isEmpty()) return@apply
        fillType = PathFillType.EvenOdd
        // A pointed arch: straight sides up to where its curve springs, then two curves that meet at its point, as on the board of the courtyard.
        layer.arches.forEach { (left, right, top, spring) ->
            val pull = top + (spring - top) * ARCH_PULL
            moveTo(left, GROUND_FOOT)
            lineTo(left, spring)
            quadraticTo(left, pull, (left + right) / 2, top)
            quadraticTo(right, pull, right, spring)
            lineTo(right, GROUND_FOOT)
            close()
        }
    }

    private fun solid(layer: DrawingLayer) = Path().apply {
        // A house has a thin ledge on its roof, and its wall goes on under the line it stands on, so no gap opens where the hill falls away under it.
        layer.houses.forEach { (x, y, w, h) ->
            addRect(Rect(x, y, x + w, y + h + HOUSE_FOOT))
            addRect(Rect(x - LEDGE_OVERHANG, y - LEDGE_HEIGHT, x + w + LEDGE_OVERHANG, y))
        }
        layer.rects.forEach { (x, y, w, h) -> addRect(Rect(x, y, x + w, y + h)) }
        layer.domes.forEach { (cx, y, rx, ry) ->
            arcTo(Rect(cx - rx, y - ry, cx + rx, y + ry), 180f, 180f, forceMoveTo = true)
            close()
        }
        layer.circles.forEach { (cx, cy, r) -> addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
    }
}

/**
 * The sea of a drawing, from [y] down, painted over the layer numbered [after]: the windows above it that shine again on it ([windows]: x, width and order of each), the lamps over it
 * ([lamps]: their x) and the glints of the day ([glints]: x, y and length, from a fixed seed so they stand still).
 */
internal class Water(val y: Float, val after: Int, drawing: Drawing, width: Float) {
    val windows: List<List<Float>> = drawing.layers.take(after + 1).flatMap { it.windows }.filter { it[1] < y }.map { (x, _, w, _, order) -> listOf(x, w, order) }
    val lamps: List<Float> = drawing.lamps.filter { it[1] < y }.map { it[0] }
    val glints: List<List<Float>> = Random(GLINT_SEED).let { random ->
        List(GLINTS) { listOf(width * (0.45f + 0.55f * random.nextFloat()), y + 4f + 40f * random.nextFloat(), 2.5f + 4f * random.nextFloat()) }
    }
}

private const val PAN_MARGIN = 10f
private const val SHADOW_SIDE = 0.32f
private const val EDGE_HEIGHT = 0.5f

// How far a wall goes on under the line it stands on, and the ledge on its roof, in units of the sheet.
private const val HOUSE_FOOT = 13f
private const val LEDGE_OVERHANG = 0.35f
private const val LEDGE_HEIGHT = 0.7f

// Where the control point of an arch's curve lies, as a share of the way from its point down to where it springs.
internal const val ARCH_PULL = 0.34f

private const val GLINTS = 45
private const val GLINT_SEED = 33
