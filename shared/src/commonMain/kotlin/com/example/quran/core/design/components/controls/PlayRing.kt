package com.example.quran.core.design.components.controls

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/** What the round play mark of a row shows. */
sealed interface PlayRingState {
    /** Nothing plays: a play symbol in the quiet ring. */
    data object Ready : PlayRingState

    /** This is the recording in hand and it waits: the accent ring with the play symbol, so a press goes on from where it stopped. */
    data object Paused : PlayRingState

    /** It plays: the accent ring with the pause symbol. */
    data object Playing : PlayRingState

    /** The files are on their way: a ring that fills as they arrive. [fraction] of them is here, or null until the size is known. */
    data class Getting(val fraction: Float?) : PlayRingState

    /** They could not be got: the sign of trying again. */
    data object Problem : PlayRingState
}

/**
 * The play button of a row, the one ring of the whole app (the play button of a surah on the All surahs page, the hearing of a reciter, the hearing of an adhan voice): a play symbol in the thin quiet
 * ring, the same ring and symbol turning to the accent and a pause while it plays, a ring that fills while the files are on their way, and the sign of trying again if they could not be got.
 * [onDeep] is for the deep card of a page, where the accent is the card itself: the ring is the gold of the card and what plays is the ink of the card. It has no action of its own: the caller
 * makes it the one click target of its row.
 */
@Composable
fun PlayRing(state: PlayRingState, modifier: Modifier = Modifier, onDeep: Boolean = false) {
    val colors = QuranTheme.colors
    val live = state == PlayRingState.Playing || state == PlayRingState.Paused
    val spec = motionSpec<Color>(Motion.QUICK_MILLIS)
    val quietRing = if (onDeep) colors.heroOrnament else colors.edge
    val liveInk = if (onDeep) colors.onHero else colors.accent
    val restingInk = if (onDeep) colors.onHero else colors.text
    val ring by animateColorAsState(if (live) liveInk else quietRing, spec)
    val ink by animateColorAsState(if (live) liveInk else restingInk, spec)
    Box(modifier.size(PLAY_RING_TARGET), contentAlignment = Alignment.Center) {
        when (state) {
            is PlayRingState.Getting -> FillingRing(state.fraction, track = quietRing, arc = liveInk)
            PlayRingState.Problem -> RingMark(ring = quietRing, size = PLAY_RING_SIZE) { LucideIcon(LucideIcons.RefreshCw, if (onDeep) colors.onHero else colors.textSecondary, size = PROBLEM_ICON) }
            else -> RingMark(ring = ring, size = PLAY_RING_SIZE) { PlayPauseIcon(isPlaying = state == PlayRingState.Playing, tint = ink, size = PLAY_ICON) }
        }
    }
}

// A ring that fills as the files arrive. Before the size is known it shows a quarter: the words of the row say what is happening.
@Composable
private fun FillingRing(fraction: Float?, track: Color, arc: Color) {
    val shown by animateFloatAsState(fraction?.coerceIn(0f, 1f) ?: QUARTER, motionSpec(Motion.FOLLOW_MILLIS))
    Canvas(Modifier.size(PLAY_RING_SIZE)) {
        val trackWidth = TRACK.toPx()
        val arcWidth = ARC.toPx()
        drawCircle(track, style = Stroke(trackWidth), radius = size.minDimension / 2 - trackWidth / 2)
        val inset = arcWidth / 2
        drawArc(arc, startAngle = -90f, sweepAngle = 360f * shown, useCenter = false, topLeft = Offset(inset, inset), size = Size(size.width - arcWidth, size.height - arcWidth), style = Stroke(arcWidth, cap = StrokeCap.Round))
    }
}

/** The touch target of the ring, and the ring in it: the ring is 30 dp across in a target of 44 dp. */
val PLAY_RING_TARGET = 44.dp
val PLAY_RING_SIZE = 30.dp

/** The room the target gives the ring on every side. */
val PLAY_RING_ROOM = (PLAY_RING_TARGET - PLAY_RING_SIZE) / 2

/**
 * A ring at the end of a row hands its room back on that side, so the ring ends where the lines of the row end and the name keeps the room. The target stays 44 dp wide: what is given
 * back is only what the ring does not use, and the ring is drawn where it was.
 */
fun Modifier.pullRingEnd(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width - PLAY_RING_ROOM.roundToPx(), placeable.height) { placeable.placeRelative(0, 0) }
}

/**
 * A ring that begins a line hands its room back on that side, so the ring itself stands on the margin and the target reaches into it. Unlike a plain offset it also takes the room out of the width
 * the row reports, so what follows the row comes as close as it would after the ring itself, and not that room farther.
 */
fun Modifier.pullRingStart(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val room = PLAY_RING_ROOM.roundToPx()
    layout(placeable.width - room, placeable.height) { placeable.placeRelative(-room, 0) }
}

private val PLAY_ICON = 14.dp
private val PROBLEM_ICON = 16.dp
private val TRACK = 1.5.dp
private val ARC = 2.5.dp
private const val QUARTER = 0.25f
