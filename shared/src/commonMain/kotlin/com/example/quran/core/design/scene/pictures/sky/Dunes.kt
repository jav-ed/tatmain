package com.example.quran.core.design.scene.pictures.sky

import com.example.quran.core.design.scene.SceneCamera
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import com.example.quran.core.design.scene.Lcg
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.example.quran.core.design.scene.time.mixed
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.bodyX
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone

/** The horizon of the dunes as a share of the height: the sky blends from the top to here, and the far dune begins below it. */
internal const val DUNES_HORIZON = 0.64f

// The path of the sun and the moon over the dunes: it starts a little under the far dune so the dune hides its foot, and stays below the date.
internal val DUNES_PATH = BodyPath(base = DUNES_HORIZON + 16f / 390f, apex = 0.385f, frontBase = 212f / 390f)

// The prayer line stands on the near dune.
internal val DUNES_GROUND = skyGround(DUNES_HORIZON, underPrayerLine = { tone -> tone.nearLand })

// The path starts a little under the dunes, so the sun is a third behind them a couple of hundredths in.
internal val DUNES_SCENE = SkyScene(DUNES_HORIZON, DUNES_PATH, DUNES_GROUND, land = { tone, body, _, _, view -> DunesLand(tone, body, view = view) }, cutShare = 0.02f)

/** Sweeping slip faces, with a warm windward slope and a cool shadow tapering from each crest. */
@Composable
internal fun DunesLand(tone: SkyTone, body: Body?, modifier: Modifier = Modifier, view: SceneCamera = SceneCamera.Fixed) {
    Spacer(modifier.fillMaxSize().drawWithCache {
        val w = size.width
        val h = size.height
        val layers = listOf(
            Dune(w, h, .643f, .025f, .33f, false),
            Dune(w, h, .681f, .039f, .78f, true),
            Dune(w, h, .736f, .067f, .22f, false),
            Dune(w, h, .818f, .083f, .76f, true),
        )
        val light = body?.let { bodyX(it.arc.share) } ?: .48f
        val warmth = (1f - tone.night) * (1f - tone.cloudCover)
        val sand = mixed(tone.farLand, tone.horizon, .42f * warmth)
        val shadow = mixed(tone.nearLand, tone.top, .28f)
        val gleam = mixed(tone.horizon, tone.body, .45f)
        val line = Stroke(size.minDimension * .0024f)
        val grain = Path()
        val random = Lcg(1842L)
        repeat(560) {
            val x = random.next() * w
            val y = h * random.between(.65f, .89f)
            grain.moveTo(x, y)
            grain.lineTo(x + w * random.between(.001f, .006f), y - w * .0008f)
        }
        onDrawBehind {
            escarpment(tone, .674f * h, h * .168f)
            val pan = view.position() * size.minDimension
            layers.forEachIndexed { i, layer ->
                translate(left = pan * (.014f + .024f * i)) {
                    val depth = i / 3f
                    val crest = mixed(sand, tone.nearLand, depth * .59f)
                    val bed = mixed(tone.farLand, tone.nearLand, depth)
                    drawPath(layer.face, Brush.verticalGradient(listOf(crest, bed), layer.peak.y, layer.peak.y + .125f * h))
                    val lee = if (light > layer.peak.x / w) layer.left else layer.right
                    drawPath(lee, Brush.verticalGradient(listOf(shadow.copy(.54f), shadow.copy(0f)),
                        layer.peak.y, layer.peak.y + .13f * h))
                    drawPath(layer.edge, gleam, alpha = .12f + warmth * .30f, style = line)
                    if (i >= 2) repeat(5) { k ->
                        translate(top = h * (.003f + .0013f * k * k)) {
                            drawPath(layer.edge, gleam, alpha = .13f / (1 + k * .5f), style = line)
                        }
                    }
                }
            }
            translate(left = pan * .086f) { drawPath(grain, gleam, alpha = .14f, style = line) }
        }
    })
}

private class Dune(private val w: Float, private val h: Float, level: Float, private val height: Float, center: Float, reverse: Boolean) {
    val peak = Offset(w * center, h * (level - height))
    private val base = h * (level + height)
    private val slope = if (reverse) -1f else 1f
    private val start = base + slope * height * h * .44f
    private val end = base - slope * height * h * .44f
    private fun Path.up() {
        moveTo(-w * .10f, start)
        lineTo(0f, start)
        cubicTo(w * .12f, start, peak.x - .10f * w, peak.y, peak.x, peak.y)
    }
    private fun Path.down() {
        cubicTo(peak.x + .14f * w, peak.y, w * .88f, end, w, end)
        lineTo(w * 1.10f, end)
    }
    private fun Path.split() {
        cubicTo(peak.x - slope * w * .13f, base - height * h, peak.x + slope * w * .21f, base, peak.x, h)
    }
    val edge = Path().apply { up(); down() }
    val face = Path().apply {
        addPath(edge)
        lineTo(1.10f * w, h)
        lineTo(-.10f * w, h)
        close()
    }
    val left = Path().apply { up(); split(); lineTo(-.10f * w, h); close() }
    val right = Path().apply {
        moveTo(peak.x, peak.y)
        split()
        lineTo(1.10f * w, h)
        lineTo(1.10f * w, end); lineTo(w, end)
        cubicTo(w * .88f, end, peak.x + .14f * w, peak.y, peak.x, peak.y)
        close()
    }
}
