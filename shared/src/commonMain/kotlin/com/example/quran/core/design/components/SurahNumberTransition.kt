package com.example.quran.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

// Only the numbered rows of All surahs supply an origin. Never save a flight in navigation history.
private class Flight(val number: Int, val origin: Offset) {
    var destination by mutableStateOf<Offset?>(null)
    val progress = Animatable(0f)
}

private val LocalFlight = compositionLocalOf<MutableState<Flight?>?> { null }

private fun LayoutCoordinates.visibleCenter(): Offset? {
    if (!isAttached) return null
    val bounds = boundsInRoot()
    // A row at the clipped edge or a header scrolled away should have ordinary navigation.
    if (bounds.width < size.width - 1 || bounds.height < size.height - 1) return null
    return bounds.center
}

internal class SurahOrigin(private val depart: (Offset) -> Unit, modifier: Modifier) {
    private var coordinates: LayoutCoordinates? = null
    val anchor = modifier.onPlaced { coordinates = it }
    fun begin() { coordinates?.visibleCenter()?.let(depart) }
}

@Composable
internal fun rememberSurahOrigin(number: Int): SurahOrigin {
    val flight = LocalFlight.current
    return remember(number, flight) {
        SurahOrigin(
            depart = { center -> flight?.value = Flight(number, center) },
            modifier = Modifier.drawWithContent {
                val moving = flight?.value
                if (moving?.number != number || moving.destination == null) drawContent()
            },
        )
    }
}

/** Draw just one copy above both pages. Other routes, Back and reduced motion drop the overlay immediately. */
@Composable
internal fun SurahNumberHost(opened: Int?, content: @Composable (fromNumber: Boolean) -> Unit) {
    val pending = remember { mutableStateOf<Flight?>(null) }
    val reduced = LocalSystemReducesMotion.current
    val flight = pending.value
    val travel = motionSpec<Float>(Motion.SLOW_MILLIS)
    LaunchedEffect(flight, opened, reduced) {
        if (flight == null) return@LaunchedEffect
        if (!reduced && flight.number == opened) {
            // Navigation can compose the header several frames after the tap. Only the overlay waits.
            val start = withFrameNanos { it }
            while (flight.destination == null) {
                val elapsed = withFrameNanos { it } - start
                if (elapsed >= Motion.QUICK_MILLIS * 1_000_000L) break
            }
            if (flight.destination != null) flight.progress.animateTo(1f, travel)
        }
        if (pending.value === flight) pending.value = null
    }
    val fromNumber = !reduced && flight != null && opened == flight.number
    val backdrop = if (fromNumber) Modifier.background(QuranTheme.colors.background) else Modifier
    Box(Modifier.fillMaxSize().then(backdrop)) {
        CompositionLocalProvider(LocalFlight provides if (reduced) null else pending) { content(fromNumber) }
        if (fromNumber) {
            var topLeft by remember { mutableStateOf(Offset.Zero) }
            NumberMedallion(flight.number, Modifier.onGloballyPositioned { topLeft = it.positionInRoot() }
                .graphicsLayer {
                    val p = flight.progress.value
                    val target = flight.destination
                    alpha = if (target == null) 0f else 1f
                    if (target != null) {
                        // Take the leading margin first, then turn along the header rule, clear of the text.
                        val delta = target - flight.origin
                        val left = 1f - p
                        translationX = flight.origin.x + delta.x * p * p * p - topLeft.x - size.width / 2f
                        translationY = target.y - delta.y * left * left * left - topLeft.y - size.height / 2f
                    }
                }) { flight.progress.value }
        }
    }
}

/** The destination straddles the card's top rule, keeping the name and the words below it still. */
@Composable
internal fun SurahHeaderNumber(number: Int, modifier: Modifier = Modifier) {
    val flight = LocalFlight.current?.value?.takeIf { it.number == number }
    if (flight != null) {
        DisposableEffect(flight) { onDispose { flight.destination = null } }
    }
    val anchor = if (flight == null) Modifier else Modifier
        .onGloballyPositioned { flight.destination = it.visibleCenter() }
        .drawWithContent { if (flight.destination == null) drawContent() }
    // The tips pick up the gold of the ring as it settles. Only the number travels.
    val ink = QuranTheme.colors.ornament
    val finish = modifier.drawBehind {
        val p = flight?.progress?.value ?: 1f
        val reveal = ((p - .80f) * 5f).coerceIn(0f, 1f)
        if (reveal > 0f) {
            for (side in -1..1 step 2) {
                val start = center + Offset(side * 21.dp.toPx(), 0f)
                val end = start + Offset(side * 22.dp.toPx() * reveal, 0f)
                drawLine(ink, start, end, 1.dp.toPx())
                drawCircle(ink, 2.dp.toPx() * reveal, end)
            }
        }
    }
    NumberMedallion(number, finish.then(anchor)) { 1f }
}

@Composable
private fun NumberMedallion(number: Int, modifier: Modifier, progress: () -> Float) {
    val colors = QuranTheme.colors
    Box(modifier.size(HEADER_NUMBER_SIZE).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        RingNumeral(number.toString(), Modifier.graphicsLayer {
            val p = progress()
            scaleX = 1f + .18f * p
            scaleY = scaleX
        }.background(colors.background, CircleShape))
    }
}

internal val HEADER_NUMBER_SIZE = 48.dp
