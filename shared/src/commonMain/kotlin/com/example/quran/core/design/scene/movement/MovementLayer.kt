package com.example.quran.core.design.scene.movement

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.design.scene.light.SHEET_HEIGHT
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.smoothStep
import kotlin.math.max

/**
 * What moves in front of the picture: falling leaves, rain, snow or fireflies, drawn over everything (the clouds and the breeze are part of the picture itself). [wordsBottom] is where the
 * date ends, a share of the height: nothing falls or drifts over the date, it comes into view under it. [fireflies] is how brightly the fireflies shine in this light ([fireflyBrightness]).
 * Everything moves with [time], which runs only while the picture moves and is second 0 otherwise.
 */
@Composable
internal fun MovementLayer(movement: SceneMovement, tone: SkyTone, fireflies: Float, wordsBottom: Float, time: FloatState, modifier: Modifier = Modifier) {
    when (movement) {
        SceneMovement.Leaves -> Canvas(modifier.fillMaxSize()) { drawLeaves(tone, wordsBottom, time.floatValue) }
        SceneMovement.Rain -> Canvas(modifier.fillMaxSize()) { drawRain(tone, wordsBottom, time.floatValue) }
        SceneMovement.Snow -> Canvas(modifier.fillMaxSize()) { drawSnow(wordsBottom, time.floatValue) }
        SceneMovement.Fireflies -> Canvas(modifier.fillMaxSize()) { drawFireflies(fireflies, wordsBottom, time.floatValue) }
        SceneMovement.None, SceneMovement.Clouds, SceneMovement.Breeze -> Unit
    }
}

/** How brightly the fireflies shine: the most in the dark of the night, a faint glint by day, and a middle glow in the fixed light, which has no night. */
internal fun fireflyBrightness(fixedLight: Boolean, tone: SkyTone): Float = if (fixedLight) FIXED_LIGHT_BRIGHTNESS else 0.2f + 0.8f * tone.night

private const val FIXED_LIGHT_BRIGHTNESS = 0.7f

/**
 * How much of a thing that falls or drifts shows at [share] of the height: none over the date (down to [wordsBottom]), all of it once [comingIn] of the height lies under the date, and less
 * again close to the prayer line, so nothing crosses a word. Falling things come in over a fifth of the height, fireflies in less.
 */
internal fun movementFade(share: Float, wordsBottom: Float, comingIn: Float = COMING_IN): Float {
    val entering = smoothStep((share - max(FIRST_SHARE, wordsBottom)) / comingIn)
    val leaving = 1f - smoothStep((share - LEAVING_FROM) / LEAVING_OVER)
    return entering * leaving
}

// Where the date ends at least (115 units of the sheet), how long things take to come in under it, and where they begin to leave above the prayer line.
internal const val FIRST_SHARE = 115f / SHEET_HEIGHT
internal const val COMING_IN = 75f / SHEET_HEIGHT
internal const val FIREFLIES_COMING_IN = 0.06f
private const val LEAVING_FROM = 0.84f
private const val LEAVING_OVER = 0.06f
