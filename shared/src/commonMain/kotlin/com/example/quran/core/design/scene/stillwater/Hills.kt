package com.example.quran.core.design.scene.stillwater

import com.example.quran.core.design.motion.canvas.fir
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.motion.canvas.Parallax
import kotlin.math.*
import com.example.quran.core.design.motion.canvas.breeze
import androidx.compose.ui.graphics.drawscope.rotate

/** Cache the jagged ridgelines and all the fir silhouettes at the size of the drawing. */
internal class Hills(private val w: Float, private val h: Float, private val horizon: Float) {
    private val rng = Lcg(76643)
    private val unit = minOf(w, h) / 400f

    private fun ridge(values: List<Float>, forest: Float = 0f, bank: Boolean = false) = Path().apply {
        val points = if (minOf(w, h) < 280f) 120 else 300
        val trees = Path()
        val foot = if (bank) h + 1 else horizon + .55f
        moveTo(-w * .25f, foot)
        for (i in 0..points) {
            val t = (i / points.toFloat() * 1.5f - .25f)
            val u = t.coerceIn(0f, .99999f) * (values.size - 1)
            val j = u.toInt()
            val x = w * t
            val height = values[j] + (values[j+1] - values[j]) * (u - j)
            val rough = (sin(t*57) + sin(t*113)*.54f + rng.between(-1f,1f)) * unit * 1.2f
            val y = (height * h + rough).coerceAtMost(foot)
            lineTo(x, y)
            if (forest > 0 && y < foot - 1 && i % 2 == 0) {
                val edge = (abs(t - .51f) * 2f).coerceIn(0f, 1f)
                val length = (0.10f + edge.pow(3)) * forest * rng.between(.42f,1.22f)
                trees.fir(rng, x, y + 1, unit * length)
            }
        }
        lineTo(w * 1.25f, foot)
        close()
        addPath(trees)
    }

    private val distant = ridge(listOf(.36f,.39f,.35f,.31f,.365f,.377f,.422f,.401f,.43f,.452f,.421f,.455f,.395f,.362f,.399f,.32f,.368f))
    private val far = ridge(listOf(.32f,.36f,.374f,.407f,.382f,.41f,.447f,.469f,.49f,.455f,.47f,.438f,.418f,.43f,.373f,.387f,.33f))
    private val middle = ridge(listOf(.407f,.424f,.408f,.453f,.462f,.50f,.49f,.522f,.53f,.511f,.52f,.49f,.455f,.428f,.441f,.395f,.388f), 12f)
    private val near = ridge(listOf(.46f,.48f,.505f,.51f,.522f,.538f,.545f,.556f,.57f,.57f,.56f,.546f,.536f,.516f,.51f,.48f,.451f), 23f)
    private val point = ridge(listOf(.557f,.557f,.577f,.586f,.602f,.616f,.634f,.677f,.69f,.67f,.64f,.604f,.59f,.573f,.55f,.539f,.511f),68f)
    private val bank = ridge(BANK,0f,true)
    private val tall = Path().apply {
        fir(rng, .036f*w,.736f*h, .347f*h)
        fir(rng, .104f*w,.782f*h, .227f*h)
        fir(rng, .162f*w,.801f*h, .134f*h)
        fir(rng, .204f*w,.838f*h, .165f*h)
    }
    private val right = Path().apply {
        fir(rng, .85f*w,.832f*h,.128f*h)
        fir(rng, .914f*w,.793f*h,.222f*h)
        fir(rng, .963f*w,.732f*h,.305f*h)
        fir(rng, 1.02f*w,.719f*h,.391f*h)
    }

    fun ranges(scope: DrawScope, light: Light, camera: Parallax) = with(scope) {
        fun layer(path: Path, tint: Color, shift: Float) {
            translate(camera.shift(shift)) {
                drawPath(path, tint)
                scale(1f, -.82f, Offset(w / 2, horizon)) { drawPath(path, tint, alpha = .36f) }
            }
        }
        layer(distant,light.distant,4f)
        layer(far,light.far,10f)
        layer(middle,light.middle,19f)
        layer(near,light.near,29f)
        layer(point,light.shore,39f)
        val mist = light.rim
        val clear = mist.copy(alpha = 0f)
        val fog = Brush.verticalGradient(
            0f to clear, .45f to mist.copy(alpha=.13f), .5f to mist.copy(alpha=.32f),
            .59f to mist.copy(alpha=.12f), 1f to clear, startY=horizon-19*unit, endY=horizon+19*unit
        )
        drawRect(fog, Offset(0f,horizon-19*unit), Size(w,38*unit))
    }

    fun banks(scope: DrawScope, light: Light, camera: Parallax, time: Float, rain: Float) = with(scope) {
        translate(camera.shift(50f)) {
            drawPath(bank, light.ink)
            val lean = .48f + rain * .74f
            rotate(lean * breeze(time, .1f), Offset(.08f*w,.76f*h)) { drawPath(tall,light.ink) }
            rotate(lean * breeze(time, .9f), Offset(.94f*w,.76f*h)) { drawPath(right,light.ink) }
        }
    }
}

// The same shoreline bounds both the painted bank and a finger reaching for the water.
private val BANK = listOf(.678f,.706f,.76f,.79f,.84f,.88f,.955f,1.025f,1.2f,1.1f,1.01f,.94f,.875f,.811f,.788f,.736f,.67f)

internal fun bankHeightAt(x: Float): Float {
    val index = x.coerceIn(0f, 1f) * BANK.lastIndex
    val left = index.toInt().coerceAtMost(BANK.lastIndex - 1)
    return BANK[left] + (BANK[left + 1] - BANK[left]) * (index - left)
}
