package com.example.quran.core.design.components.controls.seek.selector

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons

internal val pine = Color(0xFF143D34)
internal val bronze = Color(0xFF906023)

/** The olive branch and the ribbon exchange sides together on a mirrored page. */
internal fun Modifier.olivePaper(swatch: Boolean) = drawWithCache {
    val paper = Brush.radialGradient(listOf(Color(0xFFFFFDF1), Color(0xFFF6EFDB), Color(0xFFEDE2C9)), size.center, size.width * .62f)
    val margin = if (swatch) 2.dp.toPx() else 6.dp.toPx()
    val branch = Path().apply {
        moveTo(-6f, 66f)
        quadraticTo(15f, 44f, 69f, 17f)
        moveTo(20f, 45f)
        quadraticTo(35f, 28f, 37f, 13f)
    }
    val leaf = Path().apply {
        moveTo(0f, 0f)
        quadraticTo(4f, -14f, 21f, -18f)
        quadraticTo(15f, -5f, 0f, 0f)
    }
    val olive = Color(0xFF59683D)
    val ratio = if (swatch) size.width / 82f else (size.width / 365f).coerceAtMost(density)
    onDrawBehind {
        drawRect(paper)
        drawRoundRect(bronze.copy(alpha = .37f), Offset(margin, margin),
            Size(size.width - 2 * margin, size.height - 2 * margin), CornerRadius(14.dp.toPx()), Stroke(1.dp.toPx()))
        scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
            scale(ratio, Offset.Zero) {
                drawPath(branch, bronze, style = Stroke(1f))
                fun sprig(x: Float, y: Float, tilt: Float) = translate(x, y) {
                    rotate(tilt, Offset.Zero) { drawPath(leaf, olive.copy(alpha = .77f)) }
                }
                sprig(7f, 55f, -31f)
                sprig(12f, 51f, 42f)
                sprig(27f, 41f, 32f)
                sprig(33f, 29f, -28f)
                sprig(44f, 30f, 54f)
                sprig(44f, 30f, -8f)
                sprig(60f, 22f, 39f)
                drawOval(olive, Offset(22f, 29f), Size(6f, 9f))
                drawOval(olive, Offset(51f, 36f), Size(6f, 9f))
            }
        }
    }
}

@Composable
internal fun BoxScope.Ribbon(armed: Boolean) {
    // Stay inside the dial’s reserved margin on narrow phones. The wider drag target is unchanged.
    val slot = Modifier.align(Alignment.TopEnd).fillMaxWidth(.21f).wrapContentWidth(Alignment.End)
    Box(slot.padding(end = 14.dp).size(48.dp, 72.dp).drawBehind {
        val ribbon = Path().apply {
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(center.x, size.height * .8f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(ribbon, if (armed) gold else pine)
        for (x in listOf(4.dp.toPx(), size.width - 4.dp.toPx())) {
            drawLine((if (armed) bronze else gold).copy(alpha = .45f), Offset(x, 0f), Offset(x, size.height * .95f), 1.dp.toPx())
        }
    }, contentAlignment = Alignment.TopCenter) {
        LucideIcon(LucideIcons.X, if (armed) pine else gold,
            Modifier.padding(top = 18.dp).then(if (armed) Modifier.testTag(CANCEL_TAG) else Modifier), size = 23.dp)
    }
}
