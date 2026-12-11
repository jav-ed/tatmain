package com.example.quran.core.design.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * The few light vibrations of the app, each for a moment the reader would want to feel: an ayah saved or taken out of the saved
 * ones, something taken away after the question was answered, a download that is done, a pull on a view that has come far enough to open its page, a step of the ruler under the finger that
 * seeks along a surah. They are never given for scrolling, for a plain tap or for anything the reader did not do themselves. They go through the phone's vibration of the composition
 * ([LocalHapticFeedback]), which the app gates with the reader's choice ([HapticFeedback.onlyWhen]) and which the platform
 * itself holds to the phone's setting for touch feedback (a desktop gives none).
 */
class Ticks internal constructor(private val feedback: HapticFeedback) {
    /** An ayah, a run of ayat or a dua was saved. */
    fun saved() = feedback.performHapticFeedback(HapticFeedbackType.ToggleOn)

    /** An ayah, a run of ayat or a dua was taken out of the saved ones. */
    fun unsaved() = feedback.performHapticFeedback(HapticFeedbackType.ToggleOff)

    /** What the reader wrote or gathered was taken away, after they said yes to the question. */
    fun removed() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    /** A download is done and checked. */
    fun done() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    /** The finger that pulls an open view on has come far enough that lifting it opens the full page of the view. */
    fun fullPageReached() = feedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)


    /**
     * The finger on the ruler of a seek bar has passed a tick (owner, 2026-11-06: sliding over the ayat should be felt): the finer one for each ayah while the finger steers one ayah at a time
     * ([fine]), the firmer one for each tenth while it steers the whole surah. It is the reader's own finger that makes it and what they feel is what the ruler shows; the bar keeps two ticks
     * apart so a fast hand gets a texture and not a buzz ([com.example.quran.core.design.components.controls.seek.bar.StepTicker]).
     */
    fun step(fine: Boolean) = feedback.performHapticFeedback(if (fine) HapticFeedbackType.SegmentFrequentTick else HapticFeedbackType.SegmentTick)
}

@Composable
fun rememberTicks(): Ticks {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { Ticks(feedback) }
}

/**
 * This vibration when the reader wants it, and a silent one when they switched it off (the choice under Touch and feedback in the menu).
 * Put around the whole app, it quiets everything that vibrates through the composition: the ticks above and the one the platform
 * gives on holding an ayah.
 */
fun HapticFeedback.onlyWhen(wanted: Boolean): HapticFeedback = if (wanted) this else SilentHaptics

private object SilentHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/** The gate of [onlyWhen] for a composition: the vibration the composition has now, held to [wanted]. */
@Composable
fun rememberGatedHaptics(wanted: Boolean): HapticFeedback {
    val feedback = LocalHapticFeedback.current
    return remember(feedback, wanted) { feedback.onlyWhen(wanted) }
}
