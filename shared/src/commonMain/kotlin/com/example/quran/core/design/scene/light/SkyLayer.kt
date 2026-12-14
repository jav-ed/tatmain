package com.example.quran.core.design.scene.light

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.remember
import com.example.quran.core.design.motion.canvas.Atmosphere
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.HAZE_STOP
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.mixed
import kotlin.math.sin

/**
 * The sky: a blend from the top of the screen to the horizon of the picture (below it the horizon's color holds, the land covers it; a [banded] sky is a few flat bands of the same colors)
 * and, in the dark of the night, the stars: fixed points, or with a [turning] sky stars that turn through the night with the hour ([drawTurningStars]). It is drawn once for each minute: the
 * sky only changes with the hour. The stars twinkle only while the picture moves ([time] runs); stood still they are drawn as they are at second 0.
 */
@Composable
internal fun SkyLayer(sky: SkyMoment, horizonShare: Float, time: FloatState, wordsBottom: Float, turning: Boolean, banded: Boolean, modifier: Modifier = Modifier) {
    val faintStars = remember { Atmosphere(9147L, 72) }
    Canvas(modifier.fillMaxSize()) {
        val tone = sky.tone
        if (banded) drawBands(tone) else drawRect(Brush.verticalGradient(0f to tone.top, HAZE_STOP to tone.haze, 1f to tone.horizon, startY = 0f, endY = size.height * horizonShare), size = size)
        if (tone.stars < FIRST_NIGHT) return@Canvas
        if (turning) {
            drawTurningStars(tone.stars, sky.dayShare, size.height * horizonShare, wordsBottom, time.floatValue)
        } else {
            drawStars(tone.stars, time.floatValue)
            if (!banded) clipRect(top = wordsBottom * size.height) {
                faintStars.stars(this, size.height * horizonShare, time.floatValue, STAR_COLOR.copy(alpha = tone.stars * .56f))
            }
        }
    }
}

// The flat sky of the poster: five bands from the top, each a step nearer the horizon's color, laid one over the other down to the bottom of the screen.
private val BAND_TOPS = listOf(0f, 0.2f, 0.36f, 0.5f, 0.64f)

/** The color of the banded sky [share] of the way down the screen. */
internal fun SkyTone.bandAt(share: Float): Color = mixed(top, horizon, (BAND_TOPS.count { share >= it } - 1) / (BAND_TOPS.size - 1f))

private fun DrawScope.drawBands(tone: SkyTone) {
    BAND_TOPS.forEachIndexed { index, share ->
        drawRect(mixed(tone.top, tone.horizon, index / (BAND_TOPS.size - 1f)), Offset(0f, size.height * share), Size(size.width, size.height * (1f - share)))
    }
}

// The stars are a fixed handful of points so the night looks the same every time it is drawn (nothing random in a picture that should stay calm). None stands under the date, where a
// point of light could be taken for a mark of its letters. Each is x and y as shares of the screen and a weight for its size and its light.
private val STARS = listOf(
    Triple(0.12f, 0.06f, 1.0f), Triple(0.12f, 0.17f, 0.7f), Triple(0.41f, 0.05f, 0.9f), Triple(0.88f, 0.17f, 0.6f), Triple(0.18f, 0.24f, 0.8f),
    Triple(0.9f, 0.08f, 0.8f), Triple(0.62f, 0.07f, 0.7f), Triple(0.2f, 0.36f, 0.6f), Triple(0.84f, 0.27f, 0.7f), Triple(0.07f, 0.34f, 0.6f),
    Triple(0.3f, 0.14f, 0.6f), Triple(0.74f, 0.13f, 0.8f), Triple(0.95f, 0.31f, 0.5f),
)

internal val STAR_COLOR = Color(0xFFFFFAEB)

// No star is drawn before the night has begun, and the stars come in with it as the sky darkens.
internal const val FIRST_NIGHT = 0.02f

private fun DrawScope.drawStars(stars: Float, seconds: Float) {
    if (stars < FIRST_NIGHT) return
    val unit = size.width / SHEET_WIDTH
    STARS.forEachIndexed { index, (x, y, weight) ->
        // Each star a little brighter or dimmer than its neighbour; they twinkle while the picture moves.
        val brightness = 0.78f + 0.22f * sin(index * 1.9f + seconds * TWINKLE_SPEED)
        drawCircle(STAR_COLOR.copy(alpha = (0.6f * weight * stars * brightness).coerceIn(0f, 1f)), unit * (0.6f + weight * 0.8f), Offset(size.width * x, size.height * y))
    }
}

private const val TWINKLE_SPEED = 1.54f

/** The pictures were drawn on a screen 180 units wide and 390 high: a size is a number of these units, and a unit across is a 180th of the width of the screen the picture is drawn on. */
internal const val SHEET_WIDTH = 180f
internal const val SHEET_HEIGHT = 390f
