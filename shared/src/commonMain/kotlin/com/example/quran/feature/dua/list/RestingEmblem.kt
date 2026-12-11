package com.example.quran.feature.dua.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMark
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.design.theme.QuranTheme

/** The key of the foot of the list, the item that holds the resting emblem. */
internal const val REST_KEY = "rest"

/**
 * The emblem of a short topic, resting under its rows: large and faint, behind nothing, a rest for the eye where the list leaves the lower part of the screen empty. [room] is the height in pixels that the rows
 * leave free ([restingRoom]); the emblem is only there when there is room for it, so a list that fills the screen has none and never scrolls for it. It says nothing to a screen reader. With the page
 * [arriving] it fades in, slowly, [delayMillis] after the page opened and without rising: it rests, it does not answer.
 */
@Composable
internal fun RestingEmblem(kind: EmblemKind, room: Int, arriving: Boolean, delayMillis: Int) {
    val roomDp = with(LocalDensity.current) { room.toDp() }
    if (roomDp < MIN_ROOM) {
        // Nothing rests here: the foot is an item as high as nothing.
        Spacer(Modifier)
        return
    }
    val colors = QuranTheme.colors
    // The parts of the mark are mixed into the ornament colour by their tones, so a fainter ornament makes the whole drawing fainter and keeps its relief.
    val faint = lerp(colors.background, colors.accent, FAINT_SHARE)
    Box(Modifier.fillMaxWidth().height(roomDp).riseIn(delayMillis, arriving, Motion.SLOW_MILLIS, rise = 0.dp), contentAlignment = Alignment.Center) {
        EmblemMark(kind, minOf(MAX_SIDE, roomDp - AIR * 2), behind = colors.background, ornament = faint)
    }
}

/**
 * The free room under the rows, in pixels: the height of the list less its paddings and every item in it but the foot ([REST_KEY]). The foot is left out of the sum, so the emblem that fills the room
 * never changes the room it was made for. It is zero when the list runs past the screen, which is when some item is not in view.
 */
internal fun restingRoom(info: LazyListLayoutInfo): Int {
    val others = info.visibleItemsInfo.filter { it.key != REST_KEY }
    if (others.size != info.totalItemsCount - 1) return 0
    val free = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding - others.sumOf { it.size }
    // One pixel less than the room: the foot must never be taller than the screen by a pixel, or the list could scroll by it.
    return (free - 1).coerceAtLeast(0)
}

// The emblem is about 200 dp (the page's size in emblems_And_Motion.md) and shrinks to fit a smaller room, with air above and below; under MIN_ROOM it does not rest at all.
private val MAX_SIDE = 200.dp
private val AIR = Spacing.xl
private val MIN_ROOM = 160.dp

// How much of the accent the strongest part of the drawing keeps: the faint tone of the marks is 0.28, and the strongest part of an emblem is the full tone, so it is read as a watermark, not as a picture.
private const val FAINT_SHARE = 0.34f
