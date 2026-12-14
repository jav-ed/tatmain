package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.sin

/** Two eroded ridges, with the pass offset from the middle. One unit of height is the visible rise. */
private fun ridge(profile: List<Float>, seed: Long) = Path().apply {
    val random = Lcg(seed)
    moveTo(0f, .12f)
    for (i in 0..320) {
        val x = i / 320f
        val across = x * profile.lastIndex
        val j = across.toInt().coerceAtMost(profile.lastIndex - 1)
        val height = profile[j] + (profile[j + 1] - profile[j]) * (across - j)
        val scree = .032f * sin(61f * x) + .015f * sin(123f * x) + random.between(-.022f, .022f)
        lineTo(x, -height + scree)
    }
    lineTo(1f, .12f)
    close()
}

private val ridgeBack = ridge(listOf(.74f,.79f,.68f,.70f,.47f,.52f,.38f,.46f,.31f,.20f,.25f,.19f,.34f,.39f,.53f,.52f,.74f,.86f,.83f,.98f), 878L)
private val ridgeFront = ridge(listOf(.61f,.52f,.32f,.38f,.20f,.27f,.32f,.28f,.14f,.07f,.16f,.12f,.18f,.28f,.27f,.40f,.35f,.48f,.65f), 499L)

internal fun DrawScope.escarpment(tone: SkyTone, base: Float, rise: Float, mirrored: Boolean = false) {
    val far = mixed(tone.haze, tone.horizon, .47f)
    val near = mixed(tone.farLand, tone.haze, .42f)
    val mist = mixed(tone.horizon, near, .25f)
    withTransform({
        translate(if (mirrored) size.width else 0f, base)
        scale(if (mirrored) -size.width else size.width, rise, Offset.Zero)
    }) {
        drawPath(ridgeBack, Brush.verticalGradient(listOf(far, mist), -1f, .04f))
        drawPath(ridgeFront, Brush.verticalGradient(listOf(near, mist), -.6f, .26f))
    }
}
