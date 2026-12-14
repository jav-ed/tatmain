package com.example.quran.core.design.signature.art

import com.example.quran.core.design.signature.hex

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*

internal const val PI2 = 6.2831855f
internal fun u(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
internal fun ease(t: Float, a: Float, b: Float) = u(t, a, b).let { it * it * (3 - 2 * it) }
internal fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
internal fun col(a: Int, b: Int, t: Float) = lerp(hex(a), hex(b), t)
internal fun p(x: Number, y: Number) = Offset(x.toFloat(), y.toFloat())
internal fun p(x: Float, y: Float) = Offset(x, y)
internal fun Color.a(alpha: Float) = copy(alpha = alpha.coerceIn(0f, 1f))
internal fun DrawScope.field(brush: Brush) = drawRect(brush, size = Size(400f, 354f))
internal fun DrawScope.wash(
    c: Color,
    alpha: Float,
    x: Float,
    y: Float,
    r: Float,
    aspect: Float = 1f
) {
    if (alpha <= .0001f || r <= 0f) return
    val o = p(x, y)
    scale(1f, aspect, pivot = o) {
        drawCircle(
            Brush.radialGradient(
                0f to c.a(alpha),
                .44f to c.a(.45f * alpha),
                1f to c.a(0f),
                center = o,
                radius = r
            ), r, o
        )
    }
}

private val glintPath by lazy {
    Path().apply {
        moveTo(0f, -1f)
        quadraticTo(.05f, -.08f, .64f, 0f)
        quadraticTo(.05f, .08f, 0f, 1f)
        quadraticTo(-.05f, .08f, -.64f, 0f)
        quadraticTo(-.05f, -.08f, 0f, -1f)
    }
}

internal fun DrawScope.glint(o: Offset, r: Float, c: Color, a: Float) {
    if (a <= .01f) return
    translate(o.x, o.y) {
        scale(r, r, Offset.Zero) { drawPath(glintPath, c.a(a)) }
    }
}

internal fun DrawScope.vgrad(vararg stops: Pair<Float, Color>) =
    field(Brush.verticalGradient(*stops, startY = 0f, endY = 354f))

internal fun DrawScope.bottom(base: Color, from: Float) =
    vgrad(0f to base.a(0f), from to base.a(0f), .98f to base, 1f to base)
