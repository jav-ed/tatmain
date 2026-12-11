package com.example.quran.core.design.scene.pictures.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.backdrop.breezeStrengthAt
import com.example.quran.core.design.backdrop.windAt
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.ellipse
import com.example.quran.core.design.scene.pictures.hill
import com.example.quran.core.design.scene.pictures.onSheet
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.SkyTone
import kotlin.math.sin

/** The horizon of the tree as a share of the height: the sky blends from the top to here, and the far hill rises over it. */
internal const val TREE_HORIZON = 0.66f
private const val TREE_SHEET_HORIZON = TREE_HORIZON * SHEET_HEIGHT

// The sun and the moon rise behind the far hill and pass behind the crown of the tree, so at some hours the tree hides them.
private val TREE_PATH = BodyPath(base = TREE_HORIZON + 18f / SHEET_HEIGHT, apex = 0.355f, frontBase = 222f / SHEET_HEIGHT)

// The colors of the picture, before the light of the moment lies on them ([SkyTone.shade]).
private val FAR_HILL = Color(142, 160, 112)
private val HILL = Color(110, 142, 84)
private val NEAR_HILL = Color(86, 120, 70)
private val TRUNK = Color(82, 58, 40)
private val CROWN_DARK = Color(34, 82, 56)
private val CROWN_MIDDLE = Color(60, 120, 74)
private val CROWN_LIGHT = Color(112, 166, 92)

// The prayer line stands on the near hill; the crown begins at 160 units, so a date that grows lower than the layout of a phone may lie over it.
internal val TREE_GROUND = skyGround(
    TREE_HORIZON,
    underPrayerLine = { tone -> tone.shade(NEAR_HILL) },
    subject = { tone -> tone.shade(CROWN_DARK) },
    subjectTop = 160f / SHEET_HEIGHT,
)

// The first hill stands higher at the sun's side than the foot of the path, so the sun is half behind it a little further up its path.
internal val TREE_SCENE = SkyScene(TREE_HORIZON, TREE_PATH, TREE_GROUND, land = { tone, _, time, swaying -> TreeLand(tone, time, swaying) }, cutShare = 0.035f)

// The blobs of the crown, three layers laid one over the other, the dark one at the back (so it shows as the rim) and the light one in front (the middle): the place from the middle of the crown (104, 198) and the radius, in units of the sheet.
private val CROWN_BACK = listOf(
    Triple(-34f, 6f, 26f), Triple(-20f, -14f, 28f), Triple(0f, -26f, 30f), Triple(22f, -18f, 28f), Triple(38f, 2f, 26f), Triple(30f, 22f, 24f), Triple(4f, 28f, 28f), Triple(-24f, 24f, 24f),
)
private val CROWN_MIDDLE_LAYER = listOf(Triple(-26f, -4f, 20f), Triple(-8f, -18f, 22f), Triple(14f, -14f, 21f), Triple(28f, 2f, 19f), Triple(10f, 12f, 22f), Triple(-14f, 10f, 20f))
private val CROWN_FRONT = listOf(Triple(-22f, -14f, 13f), Triple(-4f, -24f, 14f), Triple(16f, -18f, 12f), Triple(-12f, 0f, 12f), Triple(8f, -6f, 12f), Triple(-8f, -11f, 9f))

/**
 * The land of the picture "Tree": three green hills with one tree on the nearest, its crown a heap of round shapes from dark to light. In a breeze ([swaying]) the crown and its branches lean
 * about the top of the trunk and every shape of it flutters a little; the colors are those of the light of the moment.
 */
@Composable
internal fun TreeLand(tone: SkyTone, time: FloatState, swaying: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val seconds = if (swaying) time.floatValue else 0f
        val lean = if (swaying) windAt(seconds) * breezeStrengthAt(seconds) else 0f
        onSheet(TREE_HORIZON, TREE_SHEET_HORIZON) { bottom -> drawTree(tone, bottom, lean, seconds, swaying) }
    }
}

private fun DrawScope.drawTree(tone: SkyTone, bottom: Float, lean: Float, seconds: Float, swaying: Boolean) {
    drawPath(hill(bottom, 268f, Offset(50f, 250f), Offset(104f, 258f), rightY = 246f), tone.shade(FAR_HILL))
    drawPath(hill(bottom, 292f, Offset(56f, 270f), Offset(112f, 266f), rightY = 282f), tone.shade(HILL))
    drawPath(hill(bottom, 330f, Offset(70f, 312f), Offset(180f, 328f)), tone.shade(NEAR_HILL))
    ellipse(Color(20, 30, 18).copy(alpha = 0.22f), Offset(106f, 268f), 38f, 5f)
    val trunk = tone.shade(TRUNK)
    drawPath(Path().apply {
        moveTo(98f, 270f); cubicTo(99f, 258f, 101f, 246f, 102f, 228f); lineTo(110f, 228f); cubicTo(111f, 246f, 113f, 258f, 114f, 270f); close()
    }, trunk)
    // The branches and the crown lean together about the top of the trunk.
    withTransform({ rotate(lean * LEAN_DEGREES, Offset(106f, 236f)) }) {
        listOf(Triple(Offset(105f, 240f), Offset(78f, 216f), 5f), Triple(Offset(106f, 236f), Offset(136f, 212f), 4.5f), Triple(Offset(106f, 230f), Offset(104f, 204f), 4f)).forEach { (from, to, width) ->
            drawLine(trunk, from, to, width, StrokeCap.Round)
        }
        crown(CROWN_BACK, tone.shade(CROWN_DARK), seconds, swaying, 0)
        crown(CROWN_MIDDLE_LAYER, tone.shade(CROWN_MIDDLE), seconds, swaying, 1)
        crown(CROWN_FRONT, tone.shade(CROWN_LIGHT), seconds, swaying, 2)
    }
}

// One layer of the crown: round shapes a little wider than tall. In a breeze each flutters sideways by its own small amount.
private fun DrawScope.crown(blobs: List<Triple<Float, Float, Float>>, color: Color, seconds: Float, swaying: Boolean, layer: Int) {
    blobs.forEachIndexed { index, (x, y, radius) ->
        val flutter = if (swaying) FLUTTER_UNITS * sin(seconds * 1.9f + index * 1.7f + layer * 0.8f) else 0f
        ellipse(color, Offset(104f + x * 0.9f + flutter, 198f + y * 0.9f), radius * 0.99f, radius * 0.83f)
    }
}

private const val LEAN_DEGREES = 1.4f
private const val FLUTTER_UNITS = 0.7f
