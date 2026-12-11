package com.example.quran.core.design.components.rows.places

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * One place in a list, set like a line of a table of contents (2026-12-11): a figure in gold, the name in the voice face with the Arabic name of its surah on the same line, and under them one line or
 * two of what it is ("The Cow · 286 ayat · Madinah"), each line of [detail] on its own line (a new line separates them). Nothing divides the rows but their own room.
 * It is the row of the All surahs page (the surah, juz, page and ruku lists), of the search results and of the saved ayat.
 * The Arabic name never leaves a row: at the larger text sizes ([isLargeText]) it moves from the end of the name's line to stand under the detail, so the name keeps the room it needs.
 * [arabicName] is the source's own Arabic text, drawn in the Arabic font at row size, or null for a row whose end is taken by something else (the star of a saved place).
 * A row can also answer a long press, [longClickLabel] says what for.
 */
@Composable
fun PlaceRow(
    badge: String,
    title: String,
    detail: String,
    arabicName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    /** Starts the recitation of this place without opening it, from a bare play glyph at the end of the row. Null where the row has none (the reader's setting is off, or the list offers no sound). */
    onListen: (() -> Unit)? = null,
    /** What the player does with this place: the bars stand where the figure was, and the glyph shows pause on the one that plays and says so to a screen reader. */
    audio: RowAudio = RowAudio.None,
    /** What stands at the end of a row that has no Arabic name and no play glyph: the star that takes a saved place out of its list, a symbol button of 44 dp. */
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val large = isLargeText()
    // The column of figures grows with the text, so "604" never wraps and the names stay on one edge down the list.
    val figureWidth = with(LocalDensity.current) { FIGURE_WIDTH.toDp() }
    val state = when (audio) {
        RowAudio.None -> null
        RowAudio.Playing -> "Playing"
        RowAudio.Paused -> "Paused"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = longClickLabel)
            .semantics { if (state != null) stateDescription = state }
            .heightIn(min = ROW_HEIGHT)
            // A symbol button at the end has 12 dp of room round its 20 dp glyph, so the row gives that room back and the glyph ends where the lines end.
            .padding(start = Spacing.pageSide, end = if (trailing == null && onListen == null) Spacing.pageSide else Spacing.pageSide - TRAILING_ROOM, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        // The figure stands at the top, on the line of the name, as in a table of contents; the bars of the playing place take its seat.
        Box(Modifier.width(figureWidth).align(Alignment.Top).height(with(LocalDensity.current) { typography.entry.lineHeight.toDp() }), contentAlignment = Alignment.CenterStart) {
            if (audio == RowAudio.None) {
                QuranText(badge, typography.figure.copy(fontSize = typography.body.fontSize, lineHeight = typography.body.lineHeight), color = colors.ornamentText)
            } else {
                LucideIcon(LucideIcons.AudioLines, if (audio == RowAudio.Playing) colors.accent else colors.textSecondary, size = 18.dp)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText(title, typography.entry, modifier = Modifier.weight(1f))
                if (arabicName != null && !large) ArabicName(arabicName, Modifier.height(with(LocalDensity.current) { typography.entry.lineHeight.toDp() }), Alignment.CenterEnd, Modifier.widthIn(max = 140.dp))
            }
            // Each line of the detail is its own line on screen, so a long detail breaks where it was meant to, not mid phrase.
            detail.split('\n').forEach { QuranText(text = it, style = typography.caption, color = colors.textSecondary) }
            if (large && arabicName != null) ArabicName(arabicName, Modifier.fillMaxWidth().height(NAME_HEIGHT_LARGE), Alignment.CenterEnd, lift = NAME_LIFT_LARGE)
        }
        if (onListen != null) {
            val label = when (audio) {
                RowAudio.None -> "Listen to $title"
                RowAudio.Playing -> "Pause $title"
                RowAudio.Paused -> "Resume $title"
            }
            // Bare and quiet: a hundred and fourteen of them must not shout. The row itself still opens the reader.
            SymbolButton(label, onListen) { PlayPauseIcon(audio == RowAudio.Playing, colors.text, size = LISTEN_ICON) }
        }
        trailing?.invoke()
    }
}

/**
 * The Arabic face is tall (its line is about 2.4 times the size, whatever line height is asked for), so the name is given a box of the height of its line and
 * drawn in the middle of it, free to reach over the top and the bottom of the box: the marks above and below the letters are never cut.
 */
@Composable
private fun ArabicName(name: String, box: Modifier, alignment: Alignment, text: Modifier = Modifier, lift: Dp = NAME_LIFT) {
    Box(box, contentAlignment = alignment) {
        QuranText(text = name, style = QuranTheme.typography.arabicWords.copy(fontSize = ARABIC_NAME_SIZE), modifier = text.offset(y = -lift).wrapContentHeight(align = Alignment.CenterVertically, unbounded = true))
    }
}

private val LISTEN_ICON = 14.dp

// The width of the column of figures at the normal text size; it scales with the text.
private val FIGURE_WIDTH = 28.sp

// The room of a 44 dp symbol button round its 20 dp glyph, on one side.
private val TRAILING_ROOM = 12.dp

// The room a row has at least, so a row of one line and a row of two lines of text keep the same rhythm down the list.
private val ROW_HEIGHT = 66.dp
private val ARABIC_NAME_SIZE = 23.sp
private val NAME_LIFT = 2.dp
// Under the detail (large text) the name has a line of its own.
private val NAME_HEIGHT_LARGE = 48.dp
private val NAME_LIFT_LARGE = 4.dp
