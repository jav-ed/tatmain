package com.example.quran.core.design.scene.pictures

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.scene.light.SHEET_WIDTH

/**
 * Draws [block] in the units of the sheet the pictures were drawn on: 180 units across the screen, a unit being a 180th of its width, and the line of the sheet at [sheetHorizon] units from the
 * top standing at [horizonShare] of the height. Everything is then one scale and sits at fixed distances from that line, so a tree is as round and as tall on a long phone as on a short one;
 * the block gets the bottom edge of the screen in these units, for the hills that are filled down to it.
 */
internal fun DrawScope.onSheet(horizonShare: Float, sheetHorizon: Float, block: DrawScope.(bottom: Float) -> Unit) {
    val unit = size.width / SHEET_WIDTH
    val top = size.height * horizonShare - sheetHorizon * unit
    withTransform({ translate(0f, top); scale(unit, unit, Offset.Zero) }) { block((size.height - top) / unit) }
}

/**
 * A hill filled down to [bottom]: from the left edge at [leftY] it curves through [control] to [point]; with a [rightY] the curve goes on smoothly (the second control point mirrors the first)
 * to the right edge at that height, without one [point] is the right edge.
 */
internal fun hill(bottom: Float, leftY: Float, control: Offset, point: Offset, rightY: Float? = null): Path = Path().apply {
    moveTo(0f, bottom)
    lineTo(0f, leftY)
    quadraticTo(control.x, control.y, point.x, point.y)
    if (rightY != null) quadraticTo(2f * point.x - control.x, 2f * point.y - control.y, SHEET_WIDTH, rightY)
    lineTo(SHEET_WIDTH, bottom)
    close()
}

/** An ellipse standing on [center] with the half widths [rx] and [ry]. */
internal fun DrawScope.ellipse(color: Color, center: Offset, rx: Float, ry: Float) {
    drawOval(color, Offset(center.x - rx, center.y - ry), Size(2f * rx, 2f * ry))
}

/** This path turned by [degrees] about [pivot], as a new path. */
internal fun Path.rotatedAbout(pivot: Offset, degrees: Float): Path = Path().also { turned ->
    turned.addPath(this)
    turned.transform(Matrix().apply { translate(pivot.x, pivot.y); rotateZ(degrees); translate(-pivot.x, -pivot.y) })
}
