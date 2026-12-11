package com.example.quran.core.design.components.rows.places

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.controls.RingMark
import com.example.quran.core.design.components.RingNumeral

/**
 * One place in a list: a number in a ring, a title, a detail of one or two lines (separated by a new line) and at the end the Arabic name of the surah it is in, with a
 * short [note] under it ("286 ayat") when the row has one.
 * It is the row of the All surahs page (the surah, juz, page and ruku lists) and of the saved ayat.
 * The Arabic name never leaves a row (2026-12-11): at the larger text sizes ([isLargeText]) it moves from the end to stand under the title, with the count under the detail, so the title keeps the room it needs.
 * [arabicName] is the source's own Arabic text, drawn in the Arabic font at row size, or null for a row whose end is taken by something else (the star of a saved place). A row can also answer a long press, [longClickLabel] says what for.
 */
@Composable
fun PlaceRow(
    badge: String,
    title: String,
    detail: String,
    arabicName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    /** Starts the recitation of this place without opening it, from a small play button at the end of the row. Null where the row has none. */
    onListen: (() -> Unit)? = null,
    /** What the player does with this place: the button shows pause on the one that plays and says so to a screen reader. */
    audio: RowAudio = RowAudio.None,
    /** What stands at the end of a row that has no Arabic name and no play button: the star that takes a saved place out of its list, a symbol button of 44 dp. */
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val large = isLargeText()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = longClickLabel)
            .heightIn(min = ROW_HEIGHT)
            // A symbol button at the end has 12 dp of room round its 20 dp glyph, so the row gives that room back and the glyph ends where the lines end.
            .padding(start = Spacing.pageSide, end = if (trailing == null) Spacing.pageSide else Spacing.pageSide - TRAILING_ROOM, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        RingNumeral(badge)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(title, typography.body.copy(fontWeight = FontWeight.SemiBold))
            if (large) arabicName?.let { ArabicName(it, Modifier.height(NAME_HEIGHT_LARGE), Alignment.CenterStart, lift = NAME_LIFT_LARGE) }
            // Each line of the detail is its own line on screen, so a long detail breaks where it was meant to, not mid phrase.
            detail.split('\n').forEach { QuranText(text = it, style = typography.caption, color = colors.textSecondary) }
            if (large && arabicName != null) note?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        }
        if (arabicName != null && !large) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(COUNT_GAP)) {
            ArabicName(arabicName, Modifier.height(NAME_HEIGHT), Alignment.CenterEnd, Modifier.widthIn(max = 140.dp))
            note?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        }
        // Quiet on purpose: a hundred and fourteen of them must not shout. The row itself still opens the reader.
        // It is 40 dp wide and sits close to the Arabic name, because on a narrow phone every dp taken from the title and the detail makes them wrap.
        if (onListen != null) {
            val label = when (audio) {
                RowAudio.None -> "Listen to $title"
                RowAudio.Playing -> "Pause $title"
                RowAudio.Paused -> "Resume $title"
            }
            SymbolButton(label, onListen, Modifier.width(LISTEN_WIDTH).pullLeft(LISTEN_PULL)) {
                // A thin ring like the steppers' and the gold ring of the number on the other end of the row; it takes the accent on the place that plays.
                val playing = audio != RowAudio.None
                RingMark(ring = if (playing) colors.accent else colors.edge) {
                    PlayPauseIcon(audio == RowAudio.Playing, if (playing) colors.accent else colors.text, size = LISTEN_ICON)
                }
            }
        }
        trailing?.invoke()
    }
}

/**
 * The Arabic face is tall (its line is about 2.4 times the size, whatever line height is asked for), so the name is given a box of the height a row needs and
 * drawn in the middle of it, free to reach over the top and the bottom of the box: the marks above and below the letters are never cut. It sits a little high
 * and the count has room of its own under it, because a letter like the ain of Al-An'aam reaches down to the line of the count (it touched the figures before 2026-10-21).
 */
@Composable
private fun ArabicName(name: String, box: Modifier, alignment: Alignment, text: Modifier = Modifier, lift: Dp = NAME_LIFT) {
    Box(box, contentAlignment = alignment) {
        QuranText(text = name, style = QuranTheme.typography.arabicWords.copy(fontSize = 25.sp), modifier = text.offset(y = -lift).wrapContentHeight(align = Alignment.CenterVertically, unbounded = true))
    }
}

/** The hairline between two rows of a list: it stands at the margin of the rows ([Spacing.pageSide]), so it begins and ends where their content does. */
@Composable
fun RowDivider() {
    HairlineDivider(modifier = Modifier.padding(horizontal = Spacing.pageSide))
}

// The play button at the end of a row is this wide, and is drawn this far into the space between it and the name.
private val LISTEN_WIDTH = 40.dp
private val LISTEN_PULL = 10.dp
private val LISTEN_ICON = 14.dp

// The room of a 44 dp symbol button round its 20 dp glyph, on one side.
private val TRAILING_ROOM = 12.dp

// Moves the thing [by] to the left and gives back the room, so the gap in front of it is smaller than the row's spacing.
private fun Modifier.pullLeft(by: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val pulled = by.roundToPx()
    layout(placeable.width - pulled, placeable.height) { placeable.placeRelative(-pulled, 0) }
}

// The room a row has at least, so a row of one line and a row of two lines of text keep the same rhythm down the list.
private val ROW_HEIGHT = 68.dp
private val NAME_HEIGHT = 38.dp
private val NAME_LIFT = 3.dp
// Under the title (large text) the name belongs to the line above it: it is lifted more, so it stands as far from the title as from the line below.
private val NAME_HEIGHT_LARGE = 40.dp
private val NAME_LIFT_LARGE = 8.dp
private val COUNT_GAP = 6.dp
