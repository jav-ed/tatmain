package com.example.quran.core.scene.drawing

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A drawing of ours that the app downloads and paints (owner, 2026-12-03: "our own data file of shapes and windows, served from our server and drawn by our code"): the town of the adhan
 * screen was the first. It holds shapes and window places only, never a colour: the app paints each layer in the light of the hour and lights the windows. Quran_Assets makes it
 * (`Code/Drawings/<name>.py`, one script a drawing; the form is described in `Code/Drawings/form.py`); the units are those of a sheet [width] across, with y downwards from the drawing's horizon at 0.
 *
 * Every number is a list of plain floats as the file holds them, so reading it allocates no object per house; [Drawing.parse] checks the shape of each list once, and the drawing code trusts it.
 */
@Serializable
class Drawing(
    val schema: Int,
    val origin: String,
    val drawing: String,
    val notice: String,
    val width: Float,
    val layers: List<DrawingLayer>,
    /** Lamps [cx, cy, r] that burn whenever the sky is not full day. */
    val lamps: List<List<Float>>,
    /** The circle [cx, cy, rx, ry] the doves fly by day. */
    val doves: List<Float>,
    /** A sea [y, after] from y down, painted over the layer numbered after; null where the place has none. */
    val water: List<Float>? = null,
) {
    companion object {
        private const val SCHEMA = 1
        private val json = Json { ignoreUnknownKeys = false }

        /** The drawing as the server sends it, checked whole: a drawing that breaks the form is refused, never drawn in part. */
        fun parse(text: String): Drawing {
            val drawing = json.decodeFromString<Drawing>(text)
            require(drawing.schema == SCHEMA) { "The drawing '${drawing.drawing}' has schema ${drawing.schema}, this app reads $SCHEMA" }
            require(drawing.origin == "ours") { "The drawing '${drawing.drawing}' is not marked as ours (origin '${drawing.origin}')" }
            require(drawing.width > 0f && drawing.layers.isNotEmpty()) { "The drawing '${drawing.drawing}' has no width or no layers" }
            drawing.layers.forEachIndexed { index, layer -> layer.check("${drawing.drawing}, layer $index") }
            shaped("${drawing.drawing}, lamps", drawing.lamps, size = 3)
            require(drawing.doves.size == 4) { "The doves of '${drawing.drawing}' need [cx, cy, rx, ry], found ${drawing.doves}" }
            drawing.water?.let { (y, after) ->
                require(drawing.water.size == 2 && y.isFinite() && after.toInt().toFloat() == after && after.toInt() in drawing.layers.indices) { "The sea of '${drawing.drawing}' needs [y, layer], found ${drawing.water}" }
            }
            return drawing
        }
    }
}

/**
 * One layer of a [Drawing], far to near. [tone] says how it is painted: 0 the far land of the hour, 1 the near land, above 1 the near land darkened toward black by the rest. [ground] is a line of
 * [x, y] filled down to the foot of the screen; [houses] [x, y, w, h] are walls, shaded by day; [rects] [x, y, w, h] are plain; [domes] [cx, y, rx, ry] are half an ellipse standing on y;
 * [circles] [cx, cy, r]; [windows] [x, y, w, h, order] light once the light asked for passes their order (0 to 1); [arches] [x0, x1, top, spring] are pointed openings cut out of the
 * layer, through which the layers behind show.
 */
@Serializable
class DrawingLayer(
    val tone: Float,
    val ground: List<List<Float>>,
    val houses: List<List<Float>>,
    val rects: List<List<Float>>,
    val domes: List<List<Float>>,
    val circles: List<List<Float>>,
    val windows: List<List<Float>>,
    val arches: List<List<Float>> = emptyList(),
) {
    internal fun check(where: String) {
        require(tone in 0f..2f) { "$where: the tone $tone is outside 0 to 2" }
        require(ground.size >= 2) { "$where: the ground needs at least two points" }
        shaped("$where, ground", ground, size = 2)
        shaped("$where, houses", houses, size = 4)
        shaped("$where, rects", rects, size = 4)
        shaped("$where, domes", domes, size = 4)
        shaped("$where, circles", circles, size = 3)
        shaped("$where, windows", windows, size = 5)
        shaped("$where, arches", arches, size = 4)
        require(windows.all { it[4] in 0f..1f }) { "$where: a window's order is outside 0 to 1" }
    }
}

private fun shaped(where: String, items: List<List<Float>>, size: Int) {
    items.forEach { require(it.size == size && it.all(Float::isFinite)) { "$where: $it should be $size finite numbers" } }
}
