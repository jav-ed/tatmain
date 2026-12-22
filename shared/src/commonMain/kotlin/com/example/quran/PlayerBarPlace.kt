package com.example.quran

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.BarStand
import com.example.quran.core.design.theme.BarStands
import kotlin.math.roundToInt

/**
 * Where the player bar stands. Under the screens it takes its own room, and the screens are as tall as what is left. On the home and in the reader over a scene, whose picture runs to the foot of the screen, it
 * floats over the screen instead ([floating]): the screen is the whole height, the bar stands on it as the screen says ([standForBar]) and the screen keeps its words [lift] above it.
 * The bar is laid out over the screens in every case; [Reserve] is the room it leaves under them when it does not float, and that room grows and shrinks at the pace of the screens.
 */
internal class PlayerBarPlace(
    val floating: Boolean,
    /** What the screens say about how the bar stands on them: [com.example.quran.core.design.theme.BarOverPicture]. */
    val stands: BarStands,
    /** How the bar stands, while it floats; otherwise none. */
    val standForBar: () -> BarStand?,
    /** How far the home keeps its content above the foot of its safe area for the bar to float there. */
    val lift: State<Dp>,
    /** The bar as laid out, in pixels, with the system navigation bar under it. */
    val height: MutableIntState,
    private val reserve: State<Float>,
) {
    /** The room under the screens that the bar takes when it does not float. */
    @Composable
    fun Reserve() {
        Box(Modifier.fillMaxWidth().layout { _, constraints -> layout(constraints.maxWidth, (height.intValue * reserve.value).roundToInt()) {} })
    }
}

/**
 * The place of the bar while the screen on top is one that can carry it (the home, the reader: [mayFloat]) and the bar shows ([barShown]). The bar floats only when that screen has said how it stands: one on the theme's paper
 * says nothing, and the bar is the card of the theme under it. [behindPage] is true while a page that followed a swipe on the home covers it or is about to: the room under the screens then
 * changes in one step, hidden under that page, instead of at the pace of the screens.
 */
@Composable
internal fun rememberPlayerBarPlace(mayFloat: Boolean, barShown: Boolean, behindPage: Boolean): PlayerBarPlace {
    val stands = remember { BarStands() }
    val height = remember { mutableIntStateOf(0) }
    val said by remember { derivedStateOf { stands.current != null } }
    val floating = barShown && mayFloat && said
    val floatingNow = rememberUpdatedState(floating)
    val navigationBottom = rememberUpdatedState(WindowInsets.navigationBars.getBottom(LocalDensity.current))
    val density = LocalDensity.current
    // The system navigation bar's room is already kept by the home itself (its safe area), so the lift is the bar without it.
    val lift = remember { derivedStateOf { if (floatingNow.value) with(density) { (height.intValue - navigationBottom.value).coerceAtLeast(0).toDp() } else 0.dp } }
    // A room that grew or shrank at the pace of the screens while the home shows would squeeze its picture and make its lines jump (owner, 2026-12-18), so under a page of the home it snaps.
    val reserve = remember { Animatable(if (floating) 0f else 1f) }
    val snap = rememberUpdatedState(behindPage)
    val spec = motionSpec<Float>()
    LaunchedEffect(floating) {
        val target = if (floating) 0f else 1f
        if (snap.value) reserve.snapTo(target) else reserve.animateTo(target, spec)
    }
    val standForBar = remember { { if (floatingNow.value) stands.current else null } }
    return PlayerBarPlace(floating, stands, standForBar, lift, height, reserve.asState())
}
