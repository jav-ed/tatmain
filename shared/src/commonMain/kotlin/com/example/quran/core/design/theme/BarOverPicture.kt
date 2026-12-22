package com.example.quran.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.glass.PictureBehind

/** The colors a screen with a picture of its own writes in: [ink] for the lines and [quiet] for the less important ones. */
data class PictureInk(val ink: Color, val quiet: Color) {
    companion object {
        val dimmed = PictureInk(Color.White, Color.White.copy(alpha = 0.78f))
    }
}

// Over a photograph the foreground determines the contrast, even when the page theme is light.
internal fun Color.isLightInk(): Boolean = luminance() > 0.5f

internal fun Color.pictureVeil(onLightInk: Float = 1f, onDarkInk: Float = 1f): Color =
    if (isLightInk()) Color.Black.copy(alpha = onLightInk) else Color.White.copy(alpha = onDarkInk)

/**
 * How the player bar stands on a screen with a picture of its own: it floats over the screen, a piece of glass over the picture [behind] it, written in [ink]; or, where a view of the
 * theme's has come up under it ([ink] is null), the theme's card floating on that view.
 */
data class BarStand(val ink: PictureInk?, val behind: PictureBehind)

/**
 * What the screens say about how the bar stands on them ([BarOverPicture]). Two screens are there while one gives way to the other, so each says it for itself and the one that came last counts:
 * the screen that leaves takes back only its own word.
 */
@Stable
class BarStands {
    private class Said(val by: Any, val stand: BarStand)

    private val said = mutableStateListOf<Said>()

    /** Null while no screen has a picture of its own: the bar is then the card of the theme under the screen. */
    val current: BarStand? get() = said.lastOrNull()?.stand

    fun say(by: Any, stand: BarStand) {
        val at = said.indexOfFirst { it.by === by }
        if (at < 0) said += Said(by, stand) else if (said[at].stand != stand) said[at] = Said(by, stand)
    }

    fun takeBack(by: Any) {
        said.removeAll { it.by === by }
    }
}

/** Null where nothing holds a player bar (a preview, a screen alone in a test). */
val LocalBarStands = staticCompositionLocalOf<BarStands?> { null }

/**
 * How far the content of a screen with a picture of its own has to stay up from the safe foot of the screen, so that the player bar that floats over the picture does not cover it. Zero
 * while the bar is not there or is the card under the screen.
 */
val LocalBarLift = staticCompositionLocalOf<State<Dp>> { NoLift }

private val NoLift = object : State<Dp> {
    override val value: Dp = 0.dp
}

/**
 * While this is in the composition the player bar floats over this screen instead of taking its own room under it (the home, and the reader over a scene), so nothing on the screen moves when something is opened over it
 * (owner, 2026-12-11): see [BarStand] for [ink] and [behind].
 */
@Composable
fun BarOverPicture(ink: PictureInk?, behind: PictureBehind) {
    val stands = LocalBarStands.current ?: return
    val me = remember { Any() }
    SideEffect { stands.say(me, BarStand(ink, behind)) }
    DisposableEffect(stands) { onDispose { stands.takeBack(me) } }
}
