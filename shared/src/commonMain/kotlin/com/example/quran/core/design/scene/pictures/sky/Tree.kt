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
import androidx.compose.ui.graphics.Brush
import com.example.quran.core.design.scene.time.mixed
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.backdrop.breezeStrengthAt
import com.example.quran.core.design.backdrop.windAt
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.hill
import com.example.quran.core.design.scene.pictures.onSheet
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.SkyTone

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

// The prayer line stands on the near hill; the crown begins at 155 units, so a date that grows lower than the layout of a phone may lie over it.
internal val TREE_GROUND = skyGround(
    TREE_HORIZON,
    underPrayerLine = { tone -> tone.shade(NEAR_HILL) },
    subject = { tone -> tone.shade(CROWN_DARK) },
    subjectTop = 155f / SHEET_HEIGHT,
)

// The first hill stands higher at the sun's side than the foot of the path, so the sun is half behind it a little further up its path.
internal val TREE_SCENE = SkyScene(TREE_HORIZON, TREE_PATH, TREE_GROUND, land = { tone, _, time, swaying, view -> TreeLand(tone, time, swaying, view) }, cutShare = 0.035f)

// More air between low branches, the brightest leaves on the upper left.
private val back = listOf(
    Canopy(74L, 62f, 204f, 27f, 16f), Canopy(15L, 91f, 182f, 33f, 23f),
    Canopy(45L, 127f, 193f, 35f, 23f), Canopy(93L, 146f, 212f, 23f, 15f),
    Canopy(55L, 96f, 202f, 32f, 18f),
)
private val middle = listOf(
    Canopy(67L, 64f, 195f, 23f, 15f), Canopy(28L, 105f, 177f, 23f, 17f),
    Canopy(83L, 136f, 191f, 20f, 13f), Canopy(47L, 96f, 211f, 22f, 16f),
)
private val front = listOf(Canopy(26L, 81f, 181f, 24f, 12f), Canopy(12L, 121f, 202f, 17f, 12f))

private val boughs = Path().apply {
    moveTo(102f, 250f)
    cubicTo(106f, 229f, 64f, 224f, 58f, 202f)
    cubicTo(71f, 222f, 90f, 216f, 101f, 228f)
    quadraticTo(99f, 213f, 88f, 190f)
    quadraticTo(106f, 206f, 107f, 228f)
    cubicTo(123f, 212f, 131f, 219f, 141f, 189f)
    quadraticTo(142f, 207f, 131f, 216f)
    quadraticTo(149f, 213f, 157f, 202f)
    cubicTo(151f, 227f, 114f, 216f, 111f, 249f)
    close()
}

@Composable
internal fun TreeLand(tone: SkyTone, time: FloatState, swaying: Boolean, view: SceneCamera, modifier: Modifier = Modifier) {
    val orchard = androidx.compose.runtime.remember { Orchard(olive = false) }
    Canvas(modifier.fillMaxSize()) {
        escarpment(tone, size.height * (TREE_HORIZON + .06f), size.height * .22f, mirrored = false)
        val seconds = if (swaying) time.floatValue else 0f
        val lean = if (swaying) windAt(seconds) * breezeStrengthAt(seconds) else 0f
        onSheet(TREE_HORIZON, TREE_SHEET_HORIZON) { bottom -> drawTree(tone, bottom, lean, seconds, swaying, orchard, view.position()) }
    }
}

private fun DrawScope.drawTree(tone: SkyTone, bottom: Float, lean: Float, seconds: Float, swaying: Boolean, orchard: Orchard, pan: Float) {
    hillside(hill(bottom, 268f, Offset(50f, 250f), Offset(104f, 258f), rightY = 246f), tone.shade(FAR_HILL), tone)
    orchard.distant(this, tone)
    hillside(hill(bottom, 292f, Offset(56f, 270f), Offset(112f, 266f), rightY = 282f), tone.shade(HILL), tone)
    hillside(hill(bottom, 330f, Offset(70f, 312f), Offset(180f, 328f)), tone.shade(NEAR_HILL), tone)
    orchard.grasses(this, tone)
    withTransform({ translate(-43f + 17f * pan, 0f); scale(.92f, .95f, Offset(106f, 270f)) }) {
        rootShadow(106f, 269f, 45f, Color(20, 30, 18))
        val trunk = tone.shade(TRUNK)
        val bark = Brush.horizontalGradient(listOf(mixed(trunk, tone.horizon, .27f), trunk, mixed(trunk, Color.Black, .26f)), 98f, 114f)
        drawPath(Path().apply {
            moveTo(88f, 270f)
            cubicTo(108f, 264f, 97f, 249f, 102f, 237f)
            lineTo(111f, 237f)
            cubicTo(108f, 251f, 111f, 266f, 122f, 269f)
            quadraticTo(105f, 267f, 100f, 272f)
            close()
        }, bark)
        withTransform({ rotate(lean * 1.4f, Offset(106f, 244f)) }) {
            back.forEach { it.paint(this, tone, tone.shade(CROWN_DARK), seconds, swaying) }
            drawPath(boughs, bark)
            middle.forEach { it.paint(this, tone, tone.shade(CROWN_MIDDLE), seconds, swaying) }
            front.forEach { it.paint(this, tone, tone.shade(CROWN_LIGHT), seconds, swaying) }
        }
    }
}
