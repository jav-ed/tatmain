package com.example.quran.core.design.backdrop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranColors
import com.example.quran.core.design.theme.QuranTheme

/**
 * The olive grove: branches with leaves that sway slowly in a breeze, drawn with vector code in the theme's own
 * colors (accent for the leaves, ornament gold for a few, ink for the stems). Nothing here is an image, so there is
 * no license to clear and the cost in app size is a few kilobytes. When [animate] is false it is drawn once, still.
 */
@Composable
fun OliveGroveBackdrop(animate: Boolean, modifier: Modifier = Modifier) {
    val seconds = rememberSceneSeconds(animate)
    val colors = QuranTheme.colors
    val leafShape = remember { unitLeaf() }
    val branches = remember { OLIVE_BRANCHES.sortedBy { it.depth }.associateWith { it.stem() } }
    Canvas(modifier = modifier.fillMaxSize()) {
        // The time is read here, in drawing code, so a new frame redraws without recomposing anything.
        drawGrove(branches, leafShape, seconds.floatValue, colors)
    }
}

private fun DrawScope.drawGrove(branches: Map<OliveBranch, Path>, leafShape: Path, seconds: Float, colors: QuranColors) {
    // Far branches first, so near ones are drawn over them.
    for ((branch, stem) in branches) {
        val reach = branch.length * minOf(size.maxDimension, size.minDimension * 1.56f)
        val strength = BASE_STRENGTH + (1f - BASE_STRENGTH) * branch.depth
        withTransform({
            translate(branch.anchorX * size.width, branch.anchorY * size.height)
            rotate(radiansToDegrees(swayAt(branch, seconds)), pivot = Offset.Zero)
            scale(reach, reach, pivot = Offset.Zero)
        }) {
            drawPath(stem, colors.text, alpha = STEM_ALPHA * strength, style = Stroke(STEM_WIDTH.toPx() / reach, cap = StrokeCap.Round))
            drawLeaves(branch, leafShape, seconds, colors, strength)
        }
    }
}

// The stem is a line through the spine points. The scale of the transform is the branch length, so the stroke
// width is divided by it to stay a fixed number of dp.
private fun OliveBranch.stem(): Path = Path().apply {
    spine.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
}

private fun DrawScope.drawLeaves(branch: OliveBranch, leafShape: Path, seconds: Float, colors: QuranColors, strength: Float) {
    for (leaf in branch.leaves) {
        val point = branch.spine[leaf.spineIndex]
        val color = (if (leaf.isGold) colors.ornament else colors.accent).copy(alpha = LEAF_ALPHA * strength)
        val direction = point.direction + leaf.side * leaf.spreadRadians + flutterAt(leaf, seconds)
        withTransform({
            translate(point.x, point.y)
            rotate(radiansToDegrees(direction), pivot = Offset.Zero)
            scale(LEAF_LENGTH * leaf.size, LEAF_LENGTH * leaf.size, pivot = Offset.Zero)
        }) {
            drawPath(leafShape, color)
            if (branch.depth > .65f) {
                drawLine(colors.background, Offset(.03f, 0f), Offset(.8f, -.024f), .028f, alpha = .60f)
            }
        }
    }
}

// A leaf of length 1 pointing along the x axis: a slim lens, pointed at both ends, like an olive leaf.
private fun unitLeaf(): Path = Path().apply {
    moveTo(0f, 0f)
    cubicTo(.26f, -.14f, .52f, -.21f, 1f, 0f)
    quadraticTo(0.5f, LEAF_HALF_WIDTH * 2, 0f, 0f)
    close()
}

private val STEM_WIDTH = 2.dp
private const val STEM_ALPHA = 0.55f
private const val LEAF_ALPHA = 0.80f
private const val BASE_STRENGTH = 0.45f
private const val LEAF_LENGTH = 0.118f
private const val LEAF_HALF_WIDTH = 0.105f

private fun radiansToDegrees(radians: Float): Float = radians * 180f / kotlin.math.PI.toFloat()
