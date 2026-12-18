package com.example.quran.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.example.quran.core.design.motion.Motion

/*
 * How one screen gives way to another. The new screen fades in while sliding a short way (a twelfth of the width) from the
 * side it comes from, the old one fades out sliding the same short way: a calm hand-over instead of the whole screen being
 * pushed across. Going back is the same movement the other way round. With less motion asked for, the screens are swapped
 * at once.
 */

private const val SLIDE_DISTANCE_DIVISOR = 12

/** A screen opens on top of the one that was shown. */
fun <S> AnimatedContentTransitionScope<S>.screenArrives(reducedMotion: Boolean): ContentTransform = hand(reducedMotion, towardsEnd = true)

/** The screen on top is left and the one below comes back. */
fun <S> AnimatedContentTransitionScope<S>.screenReturns(reducedMotion: Boolean): ContentTransform = hand(reducedMotion, towardsEnd = false)

private fun <S> AnimatedContentTransitionScope<S>.hand(reducedMotion: Boolean, towardsEnd: Boolean): ContentTransform {
    if (reducedMotion) return fadeIn(snap()) togetherWith fadeOut(snap())
    val direction = if (towardsEnd) 1 else -1
    val slide = tween<IntOffset>(Motion.STANDARD_MILLIS + 40, easing = FastOutSlowInEasing)
    return (fadeIn(tween(Motion.STANDARD_MILLIS, easing = FastOutSlowInEasing)) + slideInHorizontally(slide) { direction * it / SLIDE_DISTANCE_DIVISOR }) togetherWith
        (fadeOut(tween(Motion.QUICK_MILLIS + 40)) + slideOutHorizontally(slide) { -direction * it / SLIDE_DISTANCE_DIVISOR })
}

// The number provides the movement. Leave the two text columns still and let the list clear first.
internal fun surahArrives(): ContentTransform =
    fadeIn(tween(Motion.STANDARD_MILLIS, delayMillis = Motion.QUICK_MILLIS / 2, easing = LinearEasing)) togetherWith
        fadeOut(tween(Motion.QUICK_MILLIS))
