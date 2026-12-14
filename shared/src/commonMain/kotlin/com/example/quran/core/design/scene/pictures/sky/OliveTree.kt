package com.example.quran.core.design.scene.pictures.sky

import com.example.quran.core.design.scene.SceneCamera
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.motion.canvas.breeze
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.backdrop.breezeStrengthAt
import com.example.quran.core.design.backdrop.windAt
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.ellipse
import com.example.quran.core.design.scene.pictures.hill
import com.example.quran.core.design.scene.pictures.onSheet
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.SkyTone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The horizon of the olive tree as a share of the height. */
internal const val OLIVE_HORIZON = 0.68f
private const val OLIVE_SHEET_HORIZON = OLIVE_HORIZON * SHEET_HEIGHT

private val OLIVE_PATH = BodyPath(base = OLIVE_HORIZON + 18f / SHEET_HEIGHT, apex = 0.37f, frontBase = 226f / SHEET_HEIGHT)

// The colors of the picture, before the light of the moment lies on them ([SkyTone.shade]): pale hills, a grey brown trunk and a crown of grey green leaves.
private val HILL = Color(196, 176, 124)
private val NEAR_HILL = Color(170, 148, 100)
private val TRUNK = Color(92, 76, 60)
private val TRUNK_DARK = Color(60, 48, 38)
private val CROWN_DARK = Color(62, 88, 60)
private val CROWN_LIGHT = Color(116, 140, 104)
private val LEAF_LIGHT = Color(176, 192, 164)
private val LEAF_DARK = Color(50, 74, 52)

// The crown begins at 155 units; the prayer line stands on the near hill.
internal val OLIVE_GROUND = skyGround(
    OLIVE_HORIZON,
    underPrayerLine = { tone -> tone.shade(NEAR_HILL) },
    subject = { tone -> tone.shade(CROWN_DARK) },
    subjectTop = 155f / SHEET_HEIGHT,
)

// The pale hills lie low at the sun's side, so only the foot of its path is behind them.
internal val OLIVE_SCENE = SkyScene(OLIVE_HORIZON, OLIVE_PATH, OLIVE_GROUND, land = { tone, _, time, swaying, view -> OliveTreeLand(tone, time, swaying, view) }, cutShare = 0f)

// The five heaps of the crown: where each stands and how wide and how tall it is, in units of the sheet.
private val HEAPS = listOf(
    floatArrayOf(60f, 194f, 34f, 19f), floatArrayOf(96f, 178f, 40f, 23f), floatArrayOf(136f, 196f, 34f, 19f), floatArrayOf(80f, 204f, 36f, 17f), floatArrayOf(118f, 208f, 36f, 17f),
)

private val crown = HEAPS.mapIndexed { i, h -> Canopy(109L + i, h[0], h[1], h[2], h[3]) }

// A leaf: where it lies, how it is turned (degrees) and whether it is a light one.
private class OliveLeaf(val x: Float, val y: Float, val turn: Float, val light: Boolean)

// 120 small leaves scattered over the heaps, the same on every device (a fixed seed).
private val LEAVES: List<OliveLeaf> by lazy {
    val random = Lcg(21)
    List(LEAF_COUNT) { index ->
        val heap = HEAPS[(random.next() * HEAPS.size).toInt().coerceAtMost(HEAPS.size - 1)]
        val angle = random.next() * 2f * PI.toFloat()
        val reach = sqrt(random.next()) * 0.92f
        OliveLeaf(heap[0] + cos(angle) * heap[2] * reach, heap[1] + sin(angle) * heap[3] * reach, (random.next() - 0.5f) * 80f + ((index % 7) - 3) * 6f, index % 3 != 0)
    }
}

/**
 * The land of the picture "Olive tree": two pale hills and an old olive tree with a twisted trunk, a hollow in it, three branches and a crown of five heaps of grey green leaves with
 * a hundred and twenty small leaves over them. In a breeze ([swaying]) the crown leans about the top of the trunk and the leaves flutter.
 */
@Composable
internal fun OliveTreeLand(tone: SkyTone, time: FloatState, swaying: Boolean, view: SceneCamera, modifier: Modifier = Modifier) {
    val orchard = androidx.compose.runtime.remember { Orchard(olive = true) }
    Canvas(modifier.fillMaxSize()) {
        escarpment(tone, size.height * (OLIVE_HORIZON + .06f), size.height * .22f, mirrored = true)
        val seconds = if (swaying) time.floatValue else 0f
        val lean = if (swaying) windAt(seconds) * breezeStrengthAt(seconds) else 0f
        onSheet(OLIVE_HORIZON, OLIVE_SHEET_HORIZON) { bottom -> drawOliveTree(tone, bottom, lean, seconds, swaying, orchard, view.position()) }
    }
}

private fun DrawScope.drawOliveTree(tone: SkyTone, bottom: Float, lean: Float, seconds: Float, swaying: Boolean, orchard: Orchard, pan: Float) {
    hillside(hill(bottom, 292f, Offset(60f, 276f), Offset(120f, 284f), rightY = 276f), tone.shade(HILL), tone)
    orchard.distant(this, tone)
    hillside(hill(bottom, 334f, Offset(80f, 318f), Offset(180f, 332f)), tone.shade(NEAR_HILL), tone)
    orchard.grasses(this, tone)
    withTransform({ translate(19f + 17f * pan, 0f); scale(.88f, .94f, Offset(100f, 290f)) }) {
        rootShadow(100f, 290f, 53f, Color(20, 20, 10))
        val trunk = tone.shade(TRUNK)
        val dark = tone.shade(TRUNK_DARK)
        drawPath(Path().apply {
            moveTo(85f, 290f); cubicTo(80f, 270f, 92f, 254f, 87f, 234f); cubicTo(85f, 224f, 92f, 216f, 98f, 212f); lineTo(106f, 214f)
            cubicTo(102f, 226f, 110f, 238f, 108f, 252f); cubicTo(106f, 268f, 114f, 280f, 112f, 292f); close()
        }, trunk)
        drawPath(Path().apply { moveTo(92f, 292f); cubicTo(90f, 272f, 98f, 258f, 96f, 240f); cubicTo(95f, 232f, 99f, 224f, 102f, 220f) }, dark, style = Stroke(2.4f, cap = StrokeCap.Round))
        ellipse(dark, Offset(97f, 258f), 3f, 8f)
        val bark = Path().apply {
            moveTo(80f, 291f)
            cubicTo(104f, 280f, 75f, 268f, 103f, 235f)
            moveTo(115f, 292f)
            cubicTo(104f, 288f, 99f, 266f, 104f, 250f)
        }
        drawPath(bark, tone.horizon, .33f, style = Stroke(1.3f, cap = StrokeCap.Round))
        // The branches and the crown lean together about the top of the trunk.
        withTransform({ rotate(lean * LEAN_DEGREES, Offset(100f, 214f)) }) {
            listOf(Triple(Offset(94f, 226f), Offset(52f, 202f), 5f), Triple(Offset(102f, 220f), Offset(150f, 196f), 5f), Triple(Offset(99f, 214f), Offset(96f, 188f), 4f)).forEach { (from, to, width) ->
                drawLine(trunk, from, to, width, StrokeCap.Round)
            }
            crown.forEachIndexed { index, branch ->
                val tint = if (index == 1 || index == 3) CROWN_LIGHT else CROWN_DARK
                branch.paint(this, tone, tone.shade(tint), seconds, swaying)
            }
            val light = tone.shade(LEAF_LIGHT).copy(alpha = LEAF_ALPHA)
            val deep = tone.shade(LEAF_DARK).copy(alpha = LEAF_ALPHA)
            val blade = Path().apply {
                moveTo(-5f, 0f)
                quadraticTo(-1f, -2.6f, 5f, 0f)
                quadraticTo(-1f, 2.2f, -5f, 0f)
                close()
            }
            LEAVES.forEachIndexed { index, leaf ->
                val flutter = if (swaying) FLUTTER_UNITS * breeze(seconds, leaf.x / 180f, index * .7f) else 0f
                withTransform({ translate(leaf.x + flutter, leaf.y); rotate(leaf.turn + flutter * 9f, Offset.Zero) }) {
                    drawPath(blade, if (leaf.light) light else deep)
                    if (leaf.light && index % 4 == 0) drawLine(tone.horizon, Offset(-3.6f, 0f), Offset(2.4f, -.3f), .38f, alpha = .55f)
                }
            }
        }
    }
}

private const val LEAF_COUNT = 120
private const val LEAF_ALPHA = 0.85f
private const val LEAN_DEGREES = 1.2f
private const val FLUTTER_UNITS = 0.6f
