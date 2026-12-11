package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.abs

// The line the book is drawn with is this wide on the screen wherever the book is drawn (the web book sets it so that it is about 1.5 px); in the units of the book it is divided by the scale.
private const val LINE_DP = 1.5f
// The finer lines (the ruled frame, the writing) and the gilt are this share of the line, as in `ink_Piece.css`.
private const val FINE = 0.6f
private const val GILT = 0.55f
// While the cover is edge-on it has no width to draw.
private const val EDGE_ON = 0.004f

private class Hand(val ink: BookInk, val unit: Float)

/**
 * Draws the book at [pose] into the whole of this scope, as large as fits and in the middle. The order is the web book's (Ink_Book.astro): the stand, then the body (page edges, the page with its
 * lines once the cover has passed over the spine, the cover, the ribbon), the body sliding and sinking as the pose says.
 */
internal fun DrawScope.drawBook(art: BookArt, ink: BookInk, pose: BookPose) {
    val fit = minOf(size.width / BOOK_VIEW_WIDTH, size.height / BOOK_VIEW_HEIGHT)
    val hand = Hand(ink, LINE_DP.dp.toPx() / fit)
    translate((size.width - BOOK_VIEW_WIDTH * fit) / 2f, (size.height - BOOK_VIEW_HEIGHT * fit) / 2f) {
        scale(fit, Offset.Zero) {
            translate(-BOOK_VIEW_X, -BOOK_VIEW_Y) {
                layers(art.stand, hand, pose)
                translate(pose.slide, pose.thump) { body(art, hand, pose) }
            }
        }
    }
}

private fun DrawScope.body(art: BookArt, hand: Hand, pose: BookPose) {
    layers(art.block, hand, pose)
    if (pose.openShown) {
        layers(art.page, hand, pose)
        art.lines.forEachIndexed { index, line ->
            // The tint grows from the start of its line while it fades in, then fades out; the words are written under it, from the right end.
            val tint = pose.tintOpacity[index]
            if (tint > 0f && pose.tintWidth[index] > 0f) {
                scale(pose.tintWidth[index], 1f, Offset(BOOK_TINT_ORIGIN_X, 0f)) { layer(line.tint, hand, drawn = 1f, fill = tint) }
            }
            layer(line.words, hand, drawn = pose.written[index], fill = 1f)
        }
    }
    // The cover turns about the spine: its width is the cosine of the turn, and past the middle it shows its inside.
    if (abs(pose.swing) > EDGE_ON) {
        scale(pose.swing, 1f, Offset(BOOK_SPINE_X, BOOK_SPINE_Y)) { layers(if (pose.outsideShown) art.outside else art.inside, hand, pose) }
    }
    if (pose.ribbon > 0f) scale(1f, pose.ribbon, Offset(BOOK_RIBBON_X, BOOK_RIBBON_Y)) { layers(art.ribbon, hand, pose) }
}

private fun DrawScope.layers(list: List<DrawnLayer>, hand: Hand, pose: BookPose) = list.forEach { layer(it, hand, pose.pen, pose.fill) }

/** One layer in its material. [drawn] is how much of a line the pen has gone along, [fill] the opacity of a filled shape. */
private fun DrawScope.layer(layer: DrawnLayer, hand: Hand, drawn: Float, fill: Float) {
    val ink = hand.ink
    when (layer.role) {
        BookRole.Line -> line(layer, ink.line, hand.unit, drawn)
        BookRole.Thread, BookRole.Writing -> line(layer, ink.line, hand.unit * FINE, drawn)
        BookRole.Gilt -> line(layer, ink.gold, hand.unit * GILT, drawn)
        BookRole.Stone -> fill(layer, ink.stone, fill)
        BookRole.Paper -> fill(layer, ink.ground, fill)
        BookRole.Inlay -> fill(layer, ink.gold, fill)
        BookRole.Ribbon -> fill(layer, ink.ribbon, fill)
        BookRole.Bound -> {
            fill(layer, ink.cloth, fill)
            line(layer, ink.line, hand.unit, drawn)
        }
        BookRole.Gold -> {
            fill(layer, ink.edge, fill)
            line(layer, ink.line, hand.unit, drawn)
        }
    }
}

private fun DrawScope.fill(layer: DrawnLayer, color: Color, alpha: Float) {
    if (alpha > 0f) drawPath(layer.path, color, alpha)
}

private fun DrawScope.line(layer: DrawnLayer, color: Color, width: Float, drawn: Float) {
    if (drawn <= 0f) return
    // One dash of the pen's length and a gap longer than any contour: every contour shows the same distance of itself from its start, which is how the web's pen goes along a path of many contours.
    val dash = if (drawn >= 1f) null else PathEffect.dashPathEffect(floatArrayOf(layer.length * drawn, layer.length * 4f))
    drawPath(layer.path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
}
