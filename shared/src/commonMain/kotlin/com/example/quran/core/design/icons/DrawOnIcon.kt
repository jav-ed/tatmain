package com.example.quran.core.design.icons

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.vector.Path as VectorPathNode

/**
 * An icon that draws itself, line by line, when it appears: the stroke grows from its start to its end (the "trim path" of
 * a vector). It is how a confirmation such as the check mark of "Copied" arrives. [icon] is any icon of [LucideIcons]; its
 * shapes are read from the vector, so nothing is drawn twice. With less motion asked for ([LocalSystemReducesMotion]) it is
 * simply there.
 */
@Composable
fun DrawOnIcon(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 20.dp, millis: Int = Motion.STANDARD_MILLIS + 100) {
    val reduced = LocalSystemReducesMotion.current
    val progress = remember(icon) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(icon, reduced) { if (!reduced) progress.animateTo(1f, tween(millis, easing = FastOutSlowInEasing)) }
    val painter = rememberVectorPainter(
        defaultWidth = icon.defaultWidth,
        defaultHeight = icon.defaultHeight,
        viewportWidth = icon.viewportWidth,
        viewportHeight = icon.viewportHeight,
        name = icon.name,
    ) { _, _ ->
        for (node in icon.root) {
            if (node !is VectorPath) error("DrawOnIcon draws icons made of paths only, ${icon.name} has a group")
            VectorPathNode(
                pathData = node.pathData,
                pathFillType = node.pathFillType,
                fill = node.fill,
                stroke = node.stroke,
                strokeLineWidth = node.strokeLineWidth,
                strokeLineCap = node.strokeLineCap,
                strokeLineJoin = node.strokeLineJoin,
                strokeLineMiter = node.strokeLineMiter,
                trimPathEnd = progress.value,
            )
        }
    }
    Image(painter = painter, contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(tint))
}
