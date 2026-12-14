package com.example.quran.core.design.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The stroke width on Lucide's 24 by 24 grid. Lucide draws every icon with 2; the app draws them a little finer, so an icon sits beside the serif of the titles
 * and the thin gold lines without looking heavy (the reference images of Project_Manag/Docs/Design/Navigation are drawn with the same width).
 */
const val LUCIDE_STROKE_WIDTH = 1.75f

/** The shapes of one icon, in drawing order. The generated [LucideIcons] file calls these, see Code/Development/Icons/lucide_to_imagevector.py. */
class LucideShapes {
    internal val shapes = mutableListOf<Pair<String, Boolean>>()

    /** A line or outline: drawn with the stroke only. [path] is SVG path text. */
    fun stroke(path: String) {
        shapes += path to false
    }

    /** A shape that is filled as well as stroked, such as the dots of some icons or the solid look of play and pause. */
    fun filledStroke(path: String) {
        shapes += path to true
    }
}

/**
 * The icons that point the way of reading (back, forward, next, previous, and the skips to the ayah or the surah before and after): they turn round in a right-to-left layout, where the steps of the player
 * stand in the order of reading. The others (a play triangle, a tick, a clock) are the same in both, as the quality rules for right-to-left say; a symmetric one needs nothing.
 */
private val MIRRORED_ICONS = setOf("chevron-left", "chevron-right", "arrow-left", "arrow-right", "skip-back", "skip-forward", "skip-back:filled", "skip-forward:filled")

/**
 * Builds one icon on Lucide's 24 by 24 grid. The paint is black: [LucideIcon] tints it with the colour of the place it is used.
 * The path text is parsed by Compose's own PathParser, so it is exactly what the SVG file says. A way-of-reading icon ([MIRRORED_ICONS]) is drawn turned round in a right-to-left layout.
 */
fun lucideIcon(name: String, build: LucideShapes.() -> Unit): ImageVector {
    val shapes = LucideShapes().apply(build).shapes
    require(shapes.isNotEmpty()) { "The icon $name has no shapes" }
    return ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = name in MIRRORED_ICONS).apply {
        for ((path, filled) in shapes) {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = LUCIDE_STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
}

/** The same glyph with a finer or heavier line, [width] on the 24 unit grid: for a mark that stands on a picture and must not weigh like a button's icon. */
fun ImageVector.withLineWidth(width: Float): ImageVector = ImageVector.Builder(name, defaultWidth, defaultHeight, viewportWidth, viewportHeight, autoMirror = autoMirror).apply {
    for (node in root) {
        require(node is VectorPath) { "The icon $name holds a group, whose line width cannot be set" }
        addPath(node.pathData, fill = node.fill, stroke = node.stroke, strokeLineWidth = width, strokeLineCap = node.strokeLineCap, strokeLineJoin = node.strokeLineJoin)
    }
}.build()

/**
 * Shows an icon of [LucideIcons] at [size] in the colour [tint]. It says nothing to a screen reader: the button around it carries
 * the description, which is what the tests and the reader look for. With [mirrors] false the icon is never turned round, for an arrow that is a place on the glass and not a way of reading (the
 * direction a finger goes on the home).
 */
@Composable
fun LucideIcon(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = IconSize.regular, mirrors: Boolean = true) {
    if (mirrors) {
        Image(imageVector = icon, contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(tint))
    } else {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Image(imageVector = icon, contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(tint))
        }
    }
}
