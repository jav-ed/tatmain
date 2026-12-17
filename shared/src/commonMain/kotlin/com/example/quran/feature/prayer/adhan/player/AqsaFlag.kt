package com.example.quran.feature.prayer.adhan.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal sealed interface FlagLayout {
    data object Full : FlagLayout
    data object Listener : FlagLayout

    // Read only during drawing. A moving sheet should never remeasure the captions to fit the flag.
    class Editor : FlagLayout {
        var headingBottom by mutableFloatStateOf(0f)
        var wordsTop by mutableFloatStateOf(0f)
    }
}

/** Tatmain Web's Aqsa/flag.ts projected into the canvas. Integrating each fold keeps the hoist
 * fixed and shortens the visible cloth as it curls. The painting stays in its own static layer. */
internal class AqsaFlag(private val layout: FlagLayout) {
    private val path = Path()
    private val x = FloatArray(STEPS + 1)
    private val y = FloatArray(STEPS + 1)
    private val light = FloatArray(STEPS + 1)
    private val colors = MutableList(STEPS + 1) { Color.Black }
    private var turn = 0f
    private var mast = Offset.Zero
    private var height = 0f

    fun draw(scope: DrawScope, t: Float, blue: Boolean) = with(scope) {
        val tall = size.height > size.width
        val editor = layout as? FlagLayout.Editor
        val room = if (editor == null) 0f else editor.wordsTop - editor.headingBottom
        if (editor != null && (editor.headingBottom <= 0f || room < Spacing.xl.toPx())) return@with
        val inset = layout == FlagLayout.Listener && tall
        height = when {
            // The lowest moving corner reaches almost one and a half cloth heights.
            editor != null -> min(size.width * .19f, room / 1.6f)
            inset -> min(size.width * .19f, size.height * .099f)
            tall -> min(size.width * .255f, size.height * .137f)
            else -> min(size.width * .14f, size.height * .24f)
        }
        val top = editor?.headingBottom ?: size.height * (if (inset) .11f else if (tall) .158f else if (blue) .265f else .215f)
        mast = Offset(size.width * (if (tall || editor != null) .046f else if (blue) .072f else .059f), top)
        val end = Offset(mast.x, size.height)
        drawLine(Color(0xff291b20), mast, end, 3.dp.toPx())
        drawLine(Color(0xffba8553), mast, end, .7.dp.toPx())
        drawCircle(Color(0xffd0a15e), 2.5.dp.toPx(), mast)
        val wind = 2.95f*t + .63f*sin(.83f*t) + .22f*sin(1.37f*t)
        turn = sin(wind)
        val gust = .5f + .31f*sin(.91f*t-.65f) + .19f*sin(1.73f*t+.21f)
        var along = 0f
        var depth = 0f
        for (i in 0..STEPS) {
            val u = i.toFloat()/STEPS
            val roll = 9.35f*u - wind + .56f + .42f*sin(4.6f*u-1.6f*t-1.4f)
            val ripple = 18.1f*u - 1.76f*wind - .55f
            val corner = u*u*u
            val angle = (.47f+.29f*u+.19f*gust)*cos(roll) + .29f*cos(ripple) +
                (.08f+.10f*corner)*sin(29f*u-2.1f*wind+2.55f)
            if (i > 0) {
                along += 2f/STEPS*cos(angle)
                depth += 2f/STEPS*sin(angle)
            }
            x[i] = along
            y[i] = u*(.24f-.17f*gust)+.079f*sin(PI.toFloat()*u) +
                u*((.036f+.048f*gust)*sin(roll-.68f)+.026f*sin(ripple)+corner*.041f*sin(1.95f-4.1f*t))
            light[i] = (.87f+.33f*sin(angle)+.28f*depth).coerceIn(.48f,1.12f)
        }
        stripe(this, 0f, .34f, Color(0xff1a1725))
        stripe(this, .333f, .67f, Color(0xfffff8f2))
        stripe(this, .664f, 1f, Color(0xff00874c))
        stripe(this, 0f, 1f, Color(0xffe11b35), triangle = true)
    }

    private fun stripe(scope: DrawScope, top: Float, bottom: Float, dye: Color, triangle: Boolean = false) {
        path.reset()
        val count = if (triangle) STEPS/3 else STEPS
        fun edge(i: Int, v: Float): Offset {
            val u = i.toFloat()/STEPS
            val curl = u*u*(.06f*sin(PI.toFloat()*v)+.088f*turn*v)
            return mast + Offset(height*(x[i]+curl), height*(y[i]+v+.038f*u*v*turn))
        }
        for (i in 0..count) {
            val v = if (triangle) .5f*i/count else 0f
            val point = edge(i, top+v)
            if (i == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        for (i in count downTo 0) {
            val point = edge(i, bottom - if (triangle) .5f*i/count else 0f)
            path.lineTo(point.x, point.y)
        }
        path.close()
        for (i in 0..STEPS) {
            val l = light[i]
            val shine = (l-.91f).coerceAtLeast(0f)
            colors[i] = Color(min(1f, dye.red*l+shine*.62f), min(1f,dye.green*l+shine*.28f),
                min(1f,dye.blue*l+.026f))
        }
        scope.drawPath(path, Brush.linearGradient(colors, mast, mast + Offset(height*x.last(), height*.16f)))
    }

    private companion object { const val STEPS = 60 }
}
