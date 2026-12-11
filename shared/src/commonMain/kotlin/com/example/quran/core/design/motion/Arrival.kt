package com.example.quran.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * True while a page that has just opened brings in its parts, and false at every later composition of the same page: after a turn of the phone, after a trip into another page and back, and once the
 * parts have all arrived ([settleMillis] after the page opened). A part that is scrolled away and back, or that leaves and returns (the topics when a search is cleared), is therefore simply there: the
 * arrival is for the opening of a page and never repeats while the reader works on it. Call it once at the top of the page and give the answer to [riseIn] of each part.
 */
@Composable
fun pageIsArriving(settleMillis: Int): Boolean {
    val seen = rememberSaveable { mutableStateOf(false) }
    var arriving by remember { mutableStateOf(!seen.value) }
    LaunchedEffect(Unit) {
        seen.value = true
        if (arriving) {
            delay(settleMillis.toLong())
            arriving = false
        }
    }
    return arriving
}

/**
 * A part of a page that arrives: [delayMillis] after the page opened it fades in while it rises a little, in the time of a screen that arrives. Each part waits a little longer than the one before, so
 * the page builds from the top. With [arriving] false ([pageIsArriving]), or with less motion asked for, the part is simply there. The layer is there in both cases, so the page keeps one shape of
 * composition when the arrival is over. A part that rests rather than answers (the faint emblem under a short list) takes the longer [durationMillis] of [Motion.SLOW_MILLIS] and no [rise]: it only fades in.
 */
@Composable
fun Modifier.riseIn(delayMillis: Int, arriving: Boolean = true, durationMillis: Int = Motion.STANDARD_MILLIS, rise: Dp = RISE): Modifier {
    val moves = arriving && !LocalSystemReducesMotion.current
    val progress = remember { Animatable(if (moves) 0f else 1f) }
    LaunchedEffect(moves) {
        if (!moves) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay(delayMillis.toLong())
        progress.animateTo(1f, tween(durationMillis, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise.toPx()
    }
}

private val RISE = 10.dp
