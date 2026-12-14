package com.example.quran.core.design.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.motionSpec

/**
 * The play symbol while the recitation is paused and the pause symbol while it plays. The one turns into the other with a
 * short fade and shrink, so a tap on the button is answered by something that moves (and by nothing that moves when less
 * motion is asked for, see [motionSpec]). Every play and pause button of the app uses this, so they all change alike.
 */
@Composable
fun PlayPauseIcon(isPlaying: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = IconSize.regular) {
    val fade = motionSpec<Float>(Motion.QUICK_MILLIS)
    AnimatedContent(
        targetState = isPlaying,
        modifier = modifier,
        transitionSpec = { (fadeIn(fade) + scaleIn(fade, initialScale = SMALLER)) togetherWith (fadeOut(fade) + scaleOut(fade, targetScale = SMALLER)) },
        label = "play or pause",
    ) { playing ->
        LucideIcon(if (playing) LucideIcons.PauseFilled else LucideIcons.PlayFilled, tint, size = size)
    }
}

private const val SMALLER = 0.6f
