package com.example.quran

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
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
import com.example.quran.core.design.theme.PictureInk
import kotlin.math.roundToInt

/**
 * Where the player bar stands. Under the screens it takes its own room, and the screens are as tall as what is left. On the home, whose own picture runs to the foot of the screen, it
 * floats over the picture instead ([floating]): the screen is the whole height, the bar is written in the ink of the picture ([inkForBar]) and the home keeps its lines [lift] above it.
 * The bar is laid out over the screens in every case; [Reserve] is the room it leaves under them when it does not float, and that room grows and shrinks at the pace of the screens.
 */
internal class PlayerBarPlace(
    val floating: Boolean,
    /** What the home tells the app (the ink of its picture, none while an open view covers it): [com.example.quran.core.design.theme.BarOverPicture]. */
    val sink: (PictureInk?) -> Unit,
    /** The ink the bar is written in: the picture's, while the bar floats, otherwise none. */
    val inkForBar: () -> PictureInk?,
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
 * The place of the bar while the screen on top is the home ([onHome]) and the bar shows ([barShown]). The bar floats only when the home has told its picture's ink: a home on the theme's
 * paper, or a home with a view open over its picture, leaves the bar as the card of the theme.
 */
@Composable
internal fun rememberPlayerBarPlace(onHome: Boolean, barShown: Boolean): PlayerBarPlace {
    val ink = remember { mutableStateOf<PictureInk?>(null) }
    val height = remember { mutableIntStateOf(0) }
    val sink = remember { { picture: PictureInk? -> ink.value = picture } }
    val inkShown by remember { derivedStateOf { ink.value != null } }
    val floating = barShown && onHome && inkShown
    val floatingNow = rememberUpdatedState(floating)
    val navigationBottom = rememberUpdatedState(WindowInsets.navigationBars.getBottom(LocalDensity.current))
    val density = LocalDensity.current
    // The system navigation bar's room is already kept by the home itself (its safe area), so the lift is the bar without it.
    val lift = remember { derivedStateOf { if (floatingNow.value) with(density) { (height.intValue - navigationBottom.value).coerceAtLeast(0).toDp() } else 0.dp } }
    val reserve = animateFloatAsState(if (floating) 0f else 1f, motionSpec())
    val inkForBar = remember { { if (floatingNow.value) ink.value else null } }
    return PlayerBarPlace(floating, sink, inkForBar, lift, height, reserve)
}
