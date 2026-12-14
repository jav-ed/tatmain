package com.example.quran.core.design.marks

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

/** The launcher's outline and dot in a tight 36 × 48 view of its 108-unit canvas. */
@Composable
internal fun TatmainDrop(ink: Color, modifier: Modifier) {
    val drop = remember { PathParser().parsePathString(DROP).toPath() }
    val stroke = remember { Stroke(STROKE, join = StrokeJoin.Round) }
    Canvas(modifier) {
        val k = minOf(size.width / VIEW_WIDTH, size.height / VIEW_HEIGHT)
        translate(center.x, center.y) {
            scale(k, k, pivot = Offset.Zero) {
                translate(-DOT_X, -VIEW_CENTER_Y) {
                    drawPath(drop, ink, style = stroke)
                    drawCircle(ink, radius = DOT_RADIUS, center = Offset(DOT_X, DOT_Y))
                }
            }
        }
    }
}

private const val DROP = "M54,29.25 C58.25,41.40 68.62,43.09 68.62,56.25 A14.62,14.62 0 0 1 39.38,56.25 C39.38,43.09 49.75,41.40 54,29.25 Z"
private const val DOT_X = 54f
private const val DOT_Y = 57.38f
private const val DOT_RADIUS = 5.17f
// The part of the icon's viewport the drop stands in, with room for its line.
private const val VIEW_WIDTH = 36f
private const val VIEW_CENTER_Y = 50f
private const val VIEW_HEIGHT = 48f
private const val STROKE = 3.82f

/** On the square Home mark, the dot sits just below the middle. */
internal const val DROP_DOT_FRACTION = .5f + (DOT_Y - VIEW_CENTER_Y) / VIEW_HEIGHT
