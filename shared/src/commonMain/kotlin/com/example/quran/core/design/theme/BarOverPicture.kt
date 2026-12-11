package com.example.quran.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The colors a screen with a picture of its own writes in: [ink] for the lines and [quiet] for the less important ones. */
data class PictureInk(val ink: Color, val quiet: Color)

/**
 * Where [BarOverPicture] tells the app the ink of the picture. The player bar reads it: with an ink it floats over the picture and is written in that ink, with none it is the card of the
 * theme under the screen. The default does nothing.
 */
val LocalPictureInkSink = staticCompositionLocalOf<(PictureInk?) -> Unit> { {} }

/**
 * How far the content of a screen with a picture of its own has to stay up from the safe foot of the screen, so that the player bar that floats over the picture does not cover it. Zero
 * while the bar is not there or is the card under the screen.
 */
val LocalBarLift = staticCompositionLocalOf<State<Dp>> { NoLift }

private val NoLift = object : State<Dp> {
    override val value: Dp = 0.dp
}

/**
 * While this is in the composition the screen's own picture is behind the player bar, so the bar stands on the picture in [ink] instead of in a card of the theme (the home, whose sky is dark
 * at night in every theme). A screen that covers the picture with something of the theme's (an open view) leaves this out, and the bar is the card again.
 */
@Composable
fun BarOverPicture(ink: PictureInk) {
    val publish = LocalPictureInkSink.current
    SideEffect { publish(ink) }
    DisposableEffect(publish) { onDispose { publish(null) } }
}
