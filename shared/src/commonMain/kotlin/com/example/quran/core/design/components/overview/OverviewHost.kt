package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.launch

/**
 * The open overview over a screen, inside the [Box] that fills it: the dim layer behind the view, the view itself ([OverviewFrame]) and Back. The dim layer darkens as the view comes, and a tap
 * on it closes the view like Back does, before Back goes to the page that is under the screen. [direction] is the way the finger brought the view, [closeLabel] is what a screen reader says for
 * the tap on the dim layer, [fullScreen] opens the full page of the view or is null where it has none, and [content] is the view. Put it where the view should be and show it while
 * [OverviewSlides.slide] is not null; [overviewFinger] is the other half, on the screen below it. [foot] is the room that something floating at the foot of the screen takes (the player
 * bar), zero when nothing does: the view keeps clear of it.
 */
@Composable
fun BoxScope.OverviewHost(slides: OverviewSlides<*>, direction: FingerDirection, spec: FiniteAnimationSpec<Float>, closeLabel: String, fullScreen: (() -> Unit)?, foot: Dp, content: @Composable () -> Unit) {
    val colors = QuranTheme.colors
    val scope = rememberCoroutineScope()
    // Back closes the overview that is open, before it goes to the page that is under the screen.
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = { scope.launch { slides.close(spec) } })
    Box(
        Modifier.fillMaxSize()
            .background(colors.scrim.copy(alpha = colors.scrim.alpha * slides.progress))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = closeLabel) { scope.launch { slides.close(spec) } },
    )
    OverviewFrame(slides, direction, spec, fullScreen, foot, content)
}
