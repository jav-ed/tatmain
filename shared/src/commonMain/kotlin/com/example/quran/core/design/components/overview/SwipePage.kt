package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.launch

/** Keep the same page throughout the drag and while open. Its own scroll and Back handlers take priority. */
@Composable
internal fun <K : Any> SwipePages(
    slides: OverviewSlides<K>,
    candidates: List<K>,
    spec: FiniteAnimationSpec<Float>,
    content: @Composable (K, close: () -> Unit) -> Unit,
) {
    val active = slides.slide?.takeIf { it.fullSize }
    val direction = active?.direction
    val scope = rememberCoroutineScope()
    val close: () -> Unit = remember(scope, slides, spec) { { scope.launch { slides.close(spec) } } }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = active != null, onBackCompleted = close)
    val vertical = direction == FingerDirection.Up || direction == FingerDirection.Down
    val scroll = if (vertical) {
        val pull = remember(slides, direction, spec) { OverviewPull(slides, direction == FingerDirection.Up, spec) }
        Modifier.nestedScroll(pull)
    } else Modifier
    val frame = if (direction == null) Modifier else Modifier.onSizeChanged {
        slides.reportExtent(if (vertical) it.height.toFloat() else it.width.toFloat())
        slides.reportReach(0f)
    }.then(scroll).graphicsLayer {
        // Directions describe physical finger travel, including on an RTL device.
        val left = 1f - slides.progress
        translationX = -direction.along(size.width, 0f) * left
        translationY = -direction.along(0f, size.height) * left
    }.background(QuranTheme.colors.background)
    PreparedPages(active?.content, candidates, Modifier.fillMaxSize().then(frame)) { content(it, close) }
}
