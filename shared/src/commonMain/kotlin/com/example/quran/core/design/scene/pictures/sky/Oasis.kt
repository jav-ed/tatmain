package com.example.quran.core.design.scene.pictures.sky

import com.example.quran.core.design.scene.SceneCamera
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import com.example.quran.core.design.motion.canvas.LakeSurface
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.motion.canvas.drawRipple
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.quran.core.design.backdrop.windAt
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.light.SHEET_WIDTH
import com.example.quran.core.design.scene.light.bodyX
import com.example.quran.core.design.scene.light.colorIn
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.skyGround
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed

/** The horizon of the oasis as a share of the height: the sky blends from the top to here, the far bank lies on it and the pond fills the screen under it. */
internal const val OASIS_HORIZON = 0.56f

// The path of the sun and the moon over the pond: it starts a little under the far bank so the bank hides its foot, and stays below the date.
internal val OASIS_PATH = BodyPath(base = OASIS_HORIZON + 12f / SHEET_HEIGHT, apex = 0.36f, frontBase = 205f / SHEET_HEIGHT)

// The pill about the next prayer stands on the water, in the lowest sixth of the screen (the middle of its two tiers is 88 % of the way down on a phone of 832 dp). The palms rise to 91 units above the
// bank, so a date that grows lower than the layout of a phone may lie over them.
private const val PRAYER_LINE_SHARE = 0.88f
private const val PALM_REACH = 91f

internal val OASIS_GROUND = skyGround(
    OASIS_HORIZON,
    underPrayerLine = { tone -> waterAt(tone, PRAYER_LINE_SHARE) },
    subject = { tone -> palmColor(tone) },
    subjectTop = OASIS_HORIZON - PALM_REACH / SHEET_HEIGHT,
)

// The far bank lies a little higher than the foot of the path, so the sun is half behind it a little further up its path than for most pictures.
internal val OASIS_SCENE = SkyScene(OASIS_HORIZON, OASIS_PATH, OASIS_GROUND, land = { tone, body, time, swaying, view -> OasisLand(tone, body, time, swaying, view) }, cutShare = 0.07f)

/**
 * The color of the water [share] of the way down the screen. It lies in the sky: at the far bank it is the horizon's color a little toward the top of the sky, and the deeper it is the
 * more it takes of the top of the sky and of the near land, so it darkens toward the viewer as a pond does.
 */
internal fun waterAt(tone: SkyTone, share: Float): Color {
    val atBank = mixed(tone.horizon, tone.haze, .42f)
    val atBottom = mixed(tone.top, Color(0xff082f40), .68f)
    return mixed(atBank, atBottom, ((share - OASIS_HORIZON) / (1f - OASIS_HORIZON)).coerceIn(0f, 1f))
}

// The palms are a silhouette a little darker than the near land, so at dusk they stand out against the sky.
private fun palmColor(tone: SkyTone): Color = mixed(tone.nearLand, Color.Black, SILHOUETTE_DARKEN)

/**
 * The land of the picture "Oasis": a low far bank with three palms on it and the pond under them, which shows the palms upside down and the light of the sun or the moon as a column of
 * short bars on the water. While the picture moves ([time] runs) the bars shimmer and a ring spreads on the water, and in a breeze ([swaying]) the palms lean and their fronds flutter.
 */
@Composable
internal fun OasisLand(tone: SkyTone, body: Body?, time: FloatState, swaying: Boolean, view: SceneCamera, modifier: Modifier = Modifier) {
    val glints = remember { LakeSurface(3127L) }
    val reeds = remember { shoreline() }
    Canvas(modifier.fillMaxSize()) {
        val seconds = time.floatValue
        // A unit of the sheet the picture was drawn on: sizes follow the width of the screen, where things stand follows its height.
        val unit = size.width / SHEET_WIDTH
        val horizon = size.height * OASIS_HORIZON
        val silhouette = palmColor(tone)
        val pan = view.position() * size.minDimension
        val palms = if (swaying) swayedPalms(windAt(seconds) * PALM_LEAN_DEGREES, seconds) else OASIS_PALMS
        escarpment(tone, horizon + 3f * unit, size.height * .147f, mirrored = true)
        drawPath(farBank(horizon, unit, size.height / SHEET_HEIGHT), mixed(tone.farLand, tone.nearLand, 0.5f))
        // The palms stand a unit above the water; their reflection hangs a unit under it.
        withTransform({ translate(pan * .074f, horizon - unit); scale(unit, unit, Offset.Zero) }) { drawPath(palms, silhouette) }
        val pond = Brush.verticalGradient(
            0f to waterAt(tone, OASIS_HORIZON), .32f to mixed(waterAt(tone, .70f), Color(0xff307e83), .35f * tone.lit),
            .74f to waterAt(tone, .88f), 1f to waterAt(tone, 1f), startY = horizon, endY = size.height,
        )
        drawRect(pond, Offset(0f, horizon), Size(size.width, size.height - horizon))
        withTransform({ translate(pan * .074f, horizon + unit); scale(unit, -unit, Offset.Zero) }) { drawPath(palms, silhouette.copy(alpha = REFLECTION_ALPHA)) }
        withTransform({ scale(1f, -.65f, Offset(size.width * .5f, horizon)) }) {
            drawPath(farBank(horizon, unit, size.height / SHEET_HEIGHT), silhouette, alpha = .3f)
        }
        val reflected = body?.colorIn(tone)?.copy(alpha = body.opacity * .86f) ?: Color.Transparent
        glints.draw(this, horizon, size.width * (body?.let { bodyX(it.arc.share) } ?: 0f), seconds,
            reflected, tone.horizon.copy(alpha = .32f))
        drawLine(tone.horizon.copy(alpha = .48f), Offset(0f, horizon), Offset(size.width, horizon), unit * .55f)
        if (seconds > 0f) drawRing(tone, horizon, unit, seconds)
        view.water?.draw(this, horizon, tone.body)
        withTransform({ translate(pan * .119f, size.height); scale(unit, minOf(unit, size.height / SHEET_HEIGHT), Offset.Zero) }) {
            drawPath(reeds, mixed(silhouette, tone.nearLand, .23f))
        }
    }
}

// The far bank is a low rise along the horizon, 4 to 10 units high.
private fun DrawScope.farBank(horizon: Float, across: Float, down: Float): Path = Path().apply {
    moveTo(0f, horizon)
    lineTo(0f, horizon - 5f * down)
    quadraticTo(45f * across, horizon - 10f * down, 90f * across, horizon - 4f * down)
    quadraticTo(135f * across, horizon + 2f * down, size.width, horizon - 6f * down)
    lineTo(size.width, horizon)
    close()
}

// A ring on the water that spreads from a place of the pond and fades, once in nine seconds.
private fun DrawScope.drawRing(tone: SkyTone, horizon: Float, unit: Float, seconds: Float) {
    val phase = (seconds % RING_SECONDS) / RING_SECONDS
    val center = Offset(52f * unit, horizon + 0.5f * (size.height - horizon))
    drawRipple(center, phase, 34f * unit, mixed(tone.horizon, Color.White, .4f).copy(alpha = .54f), rings = 2)
}

private const val SILHOUETTE_DARKEN = 0.3f
private const val REFLECTION_ALPHA = 0.3f
private const val PALM_LEAN_DEGREES = 1.6f
private const val RING_SECONDS = 9f

// Two clusters of rushes frame the pond, with the path of light left open between them.
private fun shoreline() = Path().apply {
    val rng = Lcg(3397)
    for (side in listOf(1f, -1f)) {
        val width = if (side > 0) 69f else 48f
        val edge = if (side > 0) 0f else SHEET_WIDTH
        // Continue the rushes past the frame so dragging does not expose a cut edge.
        repeat(165) {
            val t = rng.between(-23f / width, 1f)
            val x = edge + side * t * width
            val rise = (1f - t.coerceAtLeast(0f)) * (1f - t.coerceAtLeast(0f))
            val root = -rise * 34f
            val tip = root - rng.between(7f, 60f) * (.17f + .83f * rise)
            val bend = side * rng.between(-10f, 18f)
            moveTo(x, 2f)
            quadraticTo(x, tip + 10f, x + bend, tip)
            quadraticTo(x + 2.7f, tip + 13f, x + 1.8f, 2f)
            close()
        }
    }
}
