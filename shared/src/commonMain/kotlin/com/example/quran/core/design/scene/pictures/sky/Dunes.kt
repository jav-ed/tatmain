package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.scene.time.mixed
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.bodyX
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** The horizon of the dunes as a share of the height: the sky blends from the top to here, and the far dune begins below it. */
internal const val DUNES_HORIZON = 0.64f

// The path of the sun and the moon over the dunes: it starts a little under the far dune so the dune hides its foot, and stays below the date.
internal val DUNES_PATH = BodyPath(base = DUNES_HORIZON + 16f / 390f, apex = 0.385f, frontBase = 212f / 390f)

// The prayer line stands on the near dune.
internal val DUNES_GROUND = skyGround(DUNES_HORIZON, underPrayerLine = { tone -> tone.nearLand })

// The path starts a little under the dunes, so the sun is a third behind them a couple of hundredths in.
internal val DUNES_SCENE = SkyScene(DUNES_HORIZON, DUNES_PATH, DUNES_GROUND, land = { tone, body, _, _ -> DunesLand(tone, body) }, cutShare = 0.02f)

/**
 * The land of the picture "Dunes by the hour": two dunes, the far one lighter than the near one, in the colors of the light of the moment. The sun lights the far dune under it, the
 * lower it stands the stronger along the ridge; the moon leaves the dunes as they are.
 */
@Composable
internal fun DunesLand(tone: SkyTone, body: Body?, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val horizon = size.height * DUNES_HORIZON
        val far = dunePath(horizon, size.height * 0.03f, 1.15f, 0.6f)
        val rim = mixed(tone.farLand, tone.horizon, .32f)
        drawPath(far, Brush.verticalGradient(listOf(rim, tone.farLand, mixed(tone.farLand, tone.nearLand, .45f)),
            horizon - size.height * .03f, size.height * .82f))
        if (body != null && body.isSun) {
            // The light of the low sun along the ridge; with the sun high it is none at all, because a faint glow over the whole dune only shows as rings (the steps of an 8-bit gradient).
            val light = (SUN_LIGHT * body.opacity * (1f - body.arc.height).pow(1.2f)).coerceIn(0f, 1f)
            val center = Offset(size.width * bodyX(body.arc.share), horizon)
            drawPath(far, Brush.radialGradient(listOf(tone.body.copy(alpha = light), tone.body.copy(alpha = 0f)), center, size.width * SUN_LIGHT_REACH))
        }
        // A cooler lee slope crosses the sunlit sand between the two ridges.
        val fold = dunePath(size.height * .72f, size.height * .034f, .84f, -.55f)
        drawPath(fold, Brush.verticalGradient(listOf(mixed(tone.farLand, tone.nearLand, .28f), tone.nearLand),
            size.height * .68f, size.height * .85f))
        val near = dunePath(size.height * .8f, size.height * .04f, .8f, 2.1f)
        val height = size.height
        drawPath(near, Brush.verticalGradient(listOf(mixed(tone.nearLand, tone.farLand, .34f), tone.nearLand),
            height * .76f, height * .87f))
        // Wind combs the sand just below the sunlit crest.
        val stroke = Stroke(size.minDimension * .002f)
        repeat(4) { i ->
            translate(top = height * .0024f * i * (i + 1)) {
                drawPath(near, tone.horizon, alpha = .34f / (i + 1), style = stroke)
            }
        }
    }
}

// A dune is a slow wave, filled down to the bottom of the screen; the waves of the two dunes differ in length and start so they never line up.
private fun DrawScope.dunePath(baseline: Float, amplitude: Float, wavelengths: Float, phase: Float): Path = Path().apply {
    moveTo(0f, size.height)
    for (step in 0..DUNE_STEPS) {
        val share = step / DUNE_STEPS.toFloat()
        lineTo(size.width * share, baseline + amplitude * sin(2 * PI * wavelengths * share + phase).toFloat())
    }
    lineTo(size.width, size.height)
    close()
}

private const val DUNE_STEPS = 48
private const val SUN_LIGHT = 0.55f

// The reach of the sun's light along the ridge, as a share of the width.
private const val SUN_LIGHT_REACH = 115f / 180f
