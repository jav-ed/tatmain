package com.example.quran.feature.reader.ayah

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.components.text.NoticeLink
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.model.Sajdah
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.Note
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.feature.reader.ayah.translation.TranslationLine
import com.example.quran.feature.reader.ayah.translation.TranslationLines
import com.example.quran.feature.reader.marks.SajdahNote
import com.example.quran.feature.reader.notes.NoteMark
import com.example.quran.feature.reader.marks.wash

/**
 * What the reader sees for one ayah, arranged by [layout]. [translations] are the translations under the Arabic, one line each
 * (see [TranslationLine]): the text, or a short status in our own words while it loads or when none is chosen, shown in the
 * caption style so it cannot be mistaken for a translation (see [TranslationSlot]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AyahRow(
    ayah: Int,
    arabic: String,
    translations: List<TranslationLine>,
    layout: ReaderLayout,
    highlighted: Boolean,
    /** Whether this ayah is the one being recited: a bar at the start edge marks it, besides the wash of [highlighted]. */
    playing: Boolean,
    saved: Boolean,
    /** The colour the reader marked this ayah with (feature P5), or null. Its wash lies under the one of [highlighted]. */
    mark: HighlightColor?,
    /** The reader's notes that begin at this ayah (feature P4): a small mark under the text shows them, and a tap on it calls [onNotesClick]. */
    notes: List<Note>,
    onNotesClick: () -> Unit,
    /** The word recited now, while this ayah plays and its voice has word times. */
    light: WordLight? = null,
    /** Whether a recitation is being followed: the wash and the bar then move at the standard pace, so they arrive with the lit word and do not trail it. */
    following: Boolean = false,
    /** The prostration made at the end of this ayah, if one is and the reader chose to see it. */
    sajdah: Sajdah?,
    /** The digits of the number in the star after the Arabic text. */
    digits: NumberDigits,
    onLongClick: () -> Unit,
    /** A tap opens the actions in this card, or sets the end of a range while choosing one. */
    onClick: (() -> Unit)? = null,
    /** What a tap offers, standing in the card under the text while [actionsShown] (feature R14); it slides open and shut, with no slide when less motion is asked for. */
    actions: (@Composable () -> Unit)? = null,
    actionsShown: Boolean = false,
    /** The way on beside the notice of a mistake we know of in a translation of this ayah. */
    notice: NoticeLink? = null,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    // The wash fades in and out and the bar grows from the middle of the ayah (the text itself never moves). Both are read while
    // drawing, so the row is not composed again for every frame of the movement.
    // While a recitation is followed the mark moves with the voice: at the slow pace the wash still lay on the ayah before while the word of the new one was lit (design session, 2026-12-02).
    val pace = if (following) Motion.STANDARD_MILLIS else Motion.SLOW_MILLIS
    val wash = animateFloatAsState(if (highlighted) 1f else 0f, motionSpec(pace))
    // The colour the reader marked the ayah with comes in the same way, and goes over into another colour without a gap.
    val markWash = animateColorAsState(mark?.wash(colors.isDark) ?: Color.Transparent, motionSpec(Motion.STANDARD_MILLIS))
    val bar = animateFloatAsState(if (playing) 1f else 0f, motionSpec(pace))
    // Only the highlighted or marked ayah paints a wash. The others stay transparent, so the reader's background shows through the veil.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val inset = WASH_INSET.toPx()
                val air = WASH_AIR.toPx()
                val corner = CornerRadius(WASH_CORNER.toPx())
                val shapeTopLeft = Offset(inset, air)
                // The hairline under the row stays outside the shape, so each marked ayah is one soft shape on the paper and the lines between the ayat run on.
                val shapeSize = Size(size.width - 2 * inset, (size.height - HAIRLINE.toPx() - 2 * air).coerceAtLeast(0f))
                drawRoundRect(markWash.value, shapeTopLeft, shapeSize, corner)
                if (wash.value > 0f) drawRoundRect(colors.highlight, shapeTopLeft, shapeSize, corner, alpha = wash.value)
                val grown = bar.value
                if (grown > 0f) {
                    // The bar stands on the start edge of the shape and stops short of its rounded corners, so it never reaches out of the shape.
                    val barHeight = (shapeSize.height - 2 * corner.x).coerceAtLeast(0f) * grown
                    val barTop = air + (shapeSize.height - barHeight) / 2
                    drawRoundRect(colors.accent, Offset(inset, barTop), Size(PLAYING_BAR_WIDTH.toPx(), barHeight), CornerRadius(PLAYING_BAR_WIDTH.toPx() / 2), alpha = grown)
                }
            }
            // A tap chooses the ayah (feature R14: the card offers to listen from it), or while a run of ayat is being chosen moves the end of the run. Holding opens its actions at once.
            .combinedClickable(onClick = onClick ?: {}, onClickLabel = onClick?.let { ReaderPageText.chooseAyah }, onLongClick = onLongClick, onLongClickLabel = ReaderPageText.ayahActions)
            // A screen reader says which ayah is being recited and which colour it was marked with, and the flow tests find the followed ayah by it.
            .semantics {
                val states = listOfNotNull(if (playing) ReaderPageText.reciting else null, mark?.let { ReaderPageText.highlighted(it.label.lowercase()) })
                if (states.isNotEmpty()) stateDescription = states.joinToString(", ")
            },
    ) {
        when (layout) {
            ReaderLayout.ArabicOnly -> ArabicBlock(arabic, ayah, saved, digits, Modifier.padding(Spacing.l), light = light)
            ReaderLayout.TranslationOnly -> TranslationBlock(ayah, saved, translations, Modifier.padding(Spacing.l), notice)
            ReaderLayout.Stacked -> Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                ArabicBlock(arabic, ayah, saved, digits, Modifier, light = light)
                TranslationLines(translations, notice = notice)
            }
            ReaderLayout.SideBySide -> Row(
                modifier = Modifier.padding(Spacing.l).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                ArabicBlock(arabic, ayah, saved, digits, Modifier.weight(1f), light = light)
                Box(Modifier.width(HAIRLINE).fillMaxHeight().background(colors.divider))
                TranslationLines(translations, Modifier.weight(1f), notice = notice)
            }
        }
        if (sajdah != null) SajdahNote(sajdah)
        if (notes.isNotEmpty()) NoteMark(notes, onNotesClick)
        if (actions != null) {
            // The row opens under the text; where it would open past the foot of the screen the list moves only as far as the row needs, and no further. The player bar takes its own room under the reader, so the foot of the list is the foot of what can be seen.
            val reveal = remember { BringIntoViewRequester() }
            var rowSize by remember { mutableStateOf(IntSize.Zero) }
            LaunchedEffect(actionsShown, rowSize) {
                if (actionsShown && rowSize.height > 0) reveal.bringIntoView(Rect(0f, 0f, rowSize.width.toFloat(), rowSize.height.toFloat()))
            }
            AnimatedVisibility(actionsShown, enter = expandVertically(motionSpec()) + fadeIn(motionSpec()), exit = shrinkVertically(motionSpec()) + fadeOut(motionSpec())) {
                Box(Modifier.onSizeChanged { rowSize = it }.bringIntoViewRequester(reveal)) { actions() }
            }
        }
        HairlineDivider(modifier = Modifier.padding(horizontal = Spacing.l))
    }
}

// The washes are soft shapes on the paper and not bands across it: inset from the edges of the page, with a little air above and below.
private val WASH_INSET = 6.dp
private val WASH_AIR = 4.dp
private val WASH_CORNER = 14.dp
private val PLAYING_BAR_WIDTH = 3.dp
