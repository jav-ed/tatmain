package com.example.quran.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.circularReveal
import com.example.quran.core.design.theme.QuranTheme

/** The navigation transition owns the clock and keeps the landscape behind the incoming page. */
internal val menuArrival = NavDisplay.transitionSpec {
    EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished
}

@Composable
internal fun MenuArrival(dot: Offset?, content: @Composable () -> Unit) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val opening = dot != null && transition.currentState == EnterExitState.PreEnter
    val mask = if (opening) {
        val progress by transition.animateFloat(
            transitionSpec = { tween(Motion.SLOW_MILLIS) }, label = "Menu from drop",
        ) { if (it == EnterExitState.PreEnter) 0f else 1f }
        var topLeft by remember { mutableStateOf(Offset.Zero) }
        val colors = QuranTheme.colors
        val ripple = if (colors.isDark) colors.ornament else colors.background
        Modifier.onGloballyPositioned { topLeft = it.positionInRoot() }
            .circularReveal(checkNotNull(dot) - topLeft, ripple = ripple) { progress }
    } else Modifier
    Box(Modifier.fillMaxSize().then(mask)) { content() }
}
