package com.example.quran.feature.home

import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.circularReveal
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.HourTry
import com.example.quran.core.design.scene.choice.PictureTab
import com.example.quran.core.design.scene.time.previewAt
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.home.HomeSettings
import com.example.quran.feature.home.settings.picture.ScenePreview

/** Only the viewer gets free dragging. Home keeps every swipe, including ones that begin slowly. */
@Composable
internal fun HomeSceneHost(
    settings: HomeSettings,
    sky: SkyNow,
    use24Hours: Boolean,
    available: Boolean,
    onChangeBackground: () -> Unit,
    onContinueReading: () -> Unit,
    modifier: Modifier,
    home: @Composable (surface: Modifier, backgroundActions: List<CustomAccessibilityAction>, revealing: Boolean) -> Unit,
) {
    var open by rememberSaveable(settings.picture) { mutableStateOf(false) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    val reduced = LocalSystemReducesMotion.current
    val reveal = remember(open) { Animatable(if (origin == null || reduced) 1f else 0f) }
    val revealed by remember(reveal) { derivedStateOf { reveal.value == 1f } }
    val spec = motionSpec<Float>(Motion.FOLLOW_MILLIS)
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = open,
        onBackCompleted = { open = false })

    Box(modifier.fillMaxSize()) {
        // Release Home and its animation clock as soon as the viewer fills the screen.
        if (!open || !revealed) {
            val enabled = available && !open
            // A painting opens in the viewer, at full size and in any hour (since 2026-12-18 every picture with a sky is one). The quiet page has nothing to show there, so a hold goes
            // straight to the picker.
            val canExplore = settings.picture.painted != null
            val surface = if (enabled) Modifier.sceneTouch(onDoubleTap = onContinueReading.takeIf { settings.doubleTapReads }) { point ->
                if (canExplore) {
                    origin = point
                    open = true
                } else onChangeBackground()
            } else Modifier
            val actions = if (enabled) buildList {
                // Offered whatever the switch says: a screen reader takes double taps for itself, so it costs nobody a gesture.
                add(CustomAccessibilityAction(SharedPagesText.continueReading) { onContinueReading(); true })
                add(CustomAccessibilityAction(HomeText.changeBackground) { onChangeBackground(); true })
                if (canExplore) add(CustomAccessibilityAction("Explore background") {
                    origin = null
                    open = true
                    true
                })
            } else emptyList()
            home(surface, actions, open)
        }
        if (open) {
            LaunchedEffect(reveal, reduced) { reveal.animateTo(1f, spec) }
            var tried by rememberSaveable { mutableStateOf<Int?>(null) }
            val shown = remember(sky, tried) { sky.previewAt(tried) }
            val hour = if (PictureTab.previewsTime(settings)) {
                HourTry(sky.day, tried, use24Hours) { tried = it }
            } else null
            val mask = if (revealed) Modifier else Modifier.circularReveal(checkNotNull(origin)) { reveal.value }
            Box(Modifier.matchParentSize().then(mask)) {
                ScenePreview(settings, shown, hour, onChangeBackground = {
                    // Discard the temporary time. Back from the picker returns to Home.
                    open = false
                    onChangeBackground()
                }) { open = false }
            }
        }
    }
}

// HomeFace receives the press after its children. The parent overview drag keeps priority on movement.
@Composable
private fun Modifier.sceneTouch(onDoubleTap: (() -> Unit)?, onHold: (Offset) -> Unit): Modifier {
    val hold by rememberUpdatedState(onHold)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val edges by rememberUpdatedState(WindowInsets.systemGestures)
    val direction = LocalLayoutDirection.current
    val timeout = LocalViewConfiguration.current.longPressTimeoutMillis
    val reduced = LocalSystemReducesMotion.current
    val colors = QuranTheme.colors
    var point by remember { mutableStateOf<Offset?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(point, reduced, timeout) {
        progress.snapTo(0f)
        if (point != null && !reduced) {
            progress.animateTo(1f, tween(timeout.toInt(), easing = LinearEasing))
        }
    }
    return pointerInput(direction, timeout) {
        // The release of the last tap, while a second one may still follow it. A single tap does nothing here, so nothing has to wait for the second.
        var tapped: PointerInputChange? = null
        awaitEachGesture {
            val down = awaitFirstDown()
            val first = tapped?.takeIf {
                down.uptimeMillis - it.uptimeMillis <= viewConfiguration.doubleTapTimeoutMillis && (down.position - it.position).getDistance() <= DOUBLE_TAP_REACH.toPx()
            }
            tapped = null
            val start = down.position
            if (start.x <= edges.getLeft(this, direction) || start.x >= size.width - edges.getRight(this, direction) ||
                start.y <= edges.getTop(this) || start.y >= size.height - edges.getBottom(this)) return@awaitEachGesture
            point = start
            try {
                val ended = withTimeoutOrNull(timeout) {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Main).changes.singleOrNull() ?: break
                        if (change.isConsumed || change.id != down.id || (change.position - start).getDistance() > viewConfiguration.touchSlop) break
                        if (!change.pressed) {
                            if (first == null) tapped = change else doubleTap?.invoke()
                            break
                        }
                        if (awaitPointerEvent(PointerEventPass.Final).changes.any { it.isConsumed }) break
                    }
                    true
                }
                if (ended == null) hold(start)
            } finally {
                point = null
            }
        }
    }.drawWithContent {
        drawContent()
        val center = point ?: return@drawWithContent
        // Let ordinary taps pass without a flash. Keep the ring outside the fingertip.
        val sweep = (progress.value - .25f) * 480f
        if (sweep > 0f) {
            val radius = 30.dp.toPx()
            drawCircle(colors.scrim, radius, center, style = Stroke(4.dp.toPx()))
            val ring = Rect(center, radius)
            drawArc(colors.onLens, -90f, sweep, false, ring.topLeft, ring.size, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** Two taps this near to each other are one double tap: about the width of a fingertip. */
private val DOUBLE_TAP_REACH = 56.dp
