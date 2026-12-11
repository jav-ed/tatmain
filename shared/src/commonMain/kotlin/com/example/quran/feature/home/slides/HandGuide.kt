package com.example.quran.feature.home.slides

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.gestures.FingerDirection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// The teaching of a visit: after a short rest a hand shows each slide in turn, with the sentence that says it, the whole round twice, and then the home is calm again. The arrows themselves
// never move; only the hand does, and it gives way to the first touch (HomeScreen ends the teaching then).
private const val START_MILLIS = 800L
private const val BETWEEN_MILLIS = 150L
private const val ROUND_PAUSE_MILLIS = 1_200L
private const val ROUNDS = 2

// With the device asking for less motion the hand stays away: the names under the arrows stand for this long instead.
private const val STILL_MILLIS = 8_000L

/** How long a visit teaches: the rest, then [ROUNDS] rounds of [passes] passes of the hand, or the names for a while when there is no motion. */
internal fun teachMillis(passes: Int, still: Boolean): Long =
    if (still) STILL_MILLIS else START_MILLIS + ROUNDS * passes * (Motion.HAND_PASS_MILLIS + BETWEEN_MILLIS) + (ROUNDS - 1) * ROUND_PAUSE_MILLIS

/**
 * The shape of one pass of the hand, in moments of [Motion.HAND_PASS_MILLIS]: the hand arrives on the glass (and the sentence with it), follows its curve, lifts and goes, and the sentence goes
 * last. [along] is how far the pass has come, 0 to 1; each function says one thing of that moment.
 */
internal object HandPass {
    private const val ARRIVE_END = 200f
    private const val TRAVEL_END = 1_000f
    private const val LIFT_END = 1_250f
    private const val SENTENCE_OUT_START = 1_350f

    private fun millis(along: Float): Float = along * Motion.HAND_PASS_MILLIS

    /** 1 while the hand is on the glass, less while it arrives and while it lifts. */
    fun hand(along: Float): Float = minOf(millis(along) / ARRIVE_END, (LIFT_END - millis(along)) / (LIFT_END - TRAVEL_END), 1f).coerceIn(0f, 1f)

    /** How far the hand has come on its curve, 0 to 1, eased like the other travels of the app. */
    fun reach(along: Float): Float = FastOutSlowInEasing.transform(((millis(along) - ARRIVE_END) / (TRAVEL_END - ARRIVE_END)).coerceIn(0f, 1f))

    /** 1 while the sentence stands, less while it comes and while it goes. */
    fun sentence(along: Float): Float = minOf(millis(along) / ARRIVE_END, (Motion.HAND_PASS_MILLIS - millis(along)) / (Motion.HAND_PASS_MILLIS - SENTENCE_OUT_START), 1f).coerceIn(0f, 1f)
}

/**
 * The hand that shows the slides, one at a time: which slide it is on ([passing]) and how far its pass has come. It is state for the drawing only: an arrow reads [along] in its draw block, so a frame
 * of the pass redraws that arrow and recomposes nothing; only the sentence, which is a few words that change with the slide, reads [passing] when it is composed.
 */
@Stable
internal class HandGuide {
    /** The slide the hand is showing now, or null between two. */
    var passing: FingerDirection? by mutableStateOf(null)
        private set
    private var progress by mutableFloatStateOf(0f)
    private var fade by mutableFloatStateOf(1f)

    /** How far the pass of [direction] has come: 0 while the hand is not on it, up to 1 when it has gone. */
    fun along(direction: FingerDirection): Float = if (passing == direction) progress else 0f

    /** 1 for a pass that runs its course, less while a touch has ended it and it dissolves where it is. */
    val remaining: Float get() = fade

    /** One pass of the hand over the slide [direction]. */
    suspend fun show(direction: FingerDirection) {
        passing = direction
        fade = 1f
        try {
            animate(0f, 1f, animationSpec = tween(Motion.HAND_PASS_MILLIS, easing = LinearEasing)) { value, _ -> progress = value }
        } catch (ended: CancellationException) {
            // A finger that comes down in the middle of a pass ends it quickly: the hand dissolves where it is and never stays.
            withContext(NonCancellable) { animate(1f, 0f, animationSpec = tween(Motion.QUICK_MILLIS)) { value, _ -> fade = value } }
            throw ended
        } finally {
            passing = null
            progress = 0f
            fade = 1f
        }
    }
}

/**
 * Plays the teaching over [directions] (the slides that bring something) while [playing]. With the device asking for less motion the hand stays away: the arrows and the names already say it.
 * The effect ends with [playing], so the first touch stops it at once.
 */
@Composable
internal fun rememberHandGuide(directions: List<FingerDirection>, playing: Boolean): HandGuide {
    val guide = remember { HandGuide() }
    val still = LocalSystemReducesMotion.current
    LaunchedEffect(playing, directions, still) {
        if (!playing || still) return@LaunchedEffect
        delay(START_MILLIS)
        repeat(ROUNDS) { round ->
            if (round > 0) delay(ROUND_PAUSE_MILLIS)
            for (direction in directions) {
                guide.show(direction)
                delay(BETWEEN_MILLIS)
            }
        }
    }
    return guide
}
