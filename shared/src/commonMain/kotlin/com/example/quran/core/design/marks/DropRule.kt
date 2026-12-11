package com.example.quran.core.design.marks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The drop of the app's own icon between two short gold rules: the ornament under the head of a sheet that is about one surah. It says nothing, a screen reader passes it.
 * The drop is the launcher icon's path (`ic_launcher_foreground.xml`, viewport 108), drawn here so it is as sharp as the type at any size.
 */
@Composable
fun DropRule(modifier: Modifier = Modifier) {
    val ink = QuranTheme.colors.ornament
    val drop = remember { PathParser().parsePathString(DROP).toPath() }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Box(Modifier.size(width = RULE_LENGTH, height = HAIRLINE).background(ink.copy(alpha = RULE_ALPHA)))
        Canvas(Modifier.size(width = DROP_WIDTH, height = DROP_HEIGHT)) {
            val k = size.height / VIEW_HEIGHT
            scale(k, k, pivot = Offset.Zero) {
                translate(-VIEW_LEFT, -VIEW_TOP) {
                    drawPath(drop, ink, style = Stroke(STROKE, join = StrokeJoin.Round))
                    drawCircle(ink, radius = DOT_RADIUS, center = Offset(DOT_X, DOT_Y))
                }
            }
        }
        Box(Modifier.size(width = RULE_LENGTH, height = HAIRLINE).background(ink.copy(alpha = RULE_ALPHA)))
    }
}

private const val DROP = "M54,29.25 C58.25,41.40 68.62,43.09 68.62,56.25 A14.62,14.62 0 0 1 39.38,56.25 C39.38,43.09 49.75,41.40 54,29.25 Z"
private const val DOT_X = 54f
private const val DOT_Y = 57.38f
private const val DOT_RADIUS = 5.17f
// The part of the icon's viewport the drop stands in, with room for its line.
private const val VIEW_LEFT = 36f
private const val VIEW_TOP = 26f
private const val VIEW_HEIGHT = 48f
private const val STROKE = 3.82f
private val DROP_WIDTH = 12.dp
private val DROP_HEIGHT = 16.dp
private val RULE_LENGTH = 52.dp
private const val RULE_ALPHA = 0.7f
