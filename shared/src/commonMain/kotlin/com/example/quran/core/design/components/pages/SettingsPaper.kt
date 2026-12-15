package com.example.quran.core.design.components.pages

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Two cropped rosettes at the paper's edge. The spaces between the leaves form a second, finer flower. */
@Composable
internal fun SettingsPaper(modifier: Modifier = Modifier) {
    RosettePaper(modifier)
}

/** A reading panel needs one large rosette near the outer edge, leaving its leading text clear. */
@Composable
internal fun RosettePaper(modifier: Modifier = Modifier, single: Boolean = false) {
    val ink = QuranTheme.colors.ornament
    Spacer(modifier.fillMaxSize().drawWithCache {
        val radius = if (single) minOf(size.width * .52f, size.height * .90f)
        else minOf(size.width * .39f, size.height * .32f, 182.dp.toPx())
        val pen = Stroke(.78.dp.toPx())
        val hair = Stroke(.48.dp.toPx())
        val petals = Path()
        val veins = Path()
        fun at(angle: Float, distance: Float) = Offset(cos(angle), sin(angle)) * (radius * distance)
        val step = (PI / 6).toFloat()
        for (i in 0 until 12) {
            val a = i * step
            val base = at(a, .12f)
            val bud = at(a, .58f)
            val tip = at(a + step / 2, 1f)
            val next = at(a + step, .58f)
            petals.moveTo(base.x, base.y)
            val lobe = at(a - step * .47f, .34f)
            petals.quadraticTo(lobe.x, lobe.y, bud.x, bud.y)
            val other = at(a + step * .47f, .34f)
            petals.quadraticTo(other.x, other.y, base.x, base.y)
            petals.close()
            val mid = at(a + step / 2, .47f)
            petals.moveTo(bud.x, bud.y)
            petals.quadraticTo(mid.x, mid.y, next.x, next.y)
            val stem = at(a + step / 2, .70f)
            veins.moveTo(bud.x, bud.y)
            veins.quadraticTo(stem.x, stem.y, tip.x, tip.y)
            veins.quadraticTo(stem.x, stem.y, next.x, next.y)
            val seed = at(a, .69f)
            veins.addOval(Rect(seed, radius * .016f))
        }
        veins.addOval(Rect(Offset.Zero, radius * .11f))
        veins.addOval(Rect(Offset.Zero, radius * .46f))
        val dye = Brush.radialGradient(
            0f to ink.copy(alpha = .16f), .45f to ink.copy(alpha = .11f),
            .80f to ink.copy(alpha = .05f), 1f to ink.copy(alpha = 0f),
            center = Offset.Zero, radius = radius,
        )
        val rtl = layoutDirection == LayoutDirection.Rtl
        onDrawBehind {
            repeat(if (single) 1 else 2) { i ->
                val x = if ((i == 0) != rtl) size.width + radius * .07f else -radius * .07f
                val y = size.height * (if (single) .39f else if (i == 0) .16f else .88f)
                withTransform({
                    translate(x, y)
                    rotate(if (i == 0) 7.5f else -7.5f, Offset.Zero)
                }) {
                    drawPath(petals, dye, style = pen)
                    drawPath(veins, dye, style = hair)
                }
            }
        }
    })
}
