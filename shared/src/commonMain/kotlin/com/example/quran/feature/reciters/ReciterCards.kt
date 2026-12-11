package com.example.quran.feature.reciters

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.text.noWidow
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.cards.HeroPill
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.controls.PLAY_RING_ROOM
import com.example.quran.feature.reciters.sample.SampleButton
import com.example.quran.feature.reciters.sample.SampleMark
import com.example.quran.feature.reciters.sample.SampleState
import com.example.quran.core.design.components.controls.PLAY_RING_TARGET
import com.example.quran.feature.reciters.sample.sampleDescription

/*
 * The two deep cards of the reciters pages: the voice of now on the list, and the voice of a page on its page. A deep card is the one deep thing of a page, so the eye goes to the voice first
 * (the card is the shape of the goal's, a 20 dp corner with its thin gold frame 8 dp inside it).
 */

/**
 * The reciter of now on the list: the label, its face, its name and the lines that say what the recording is and where it stands. The hearing is a ring in the corner of the card, level with
 * the label, as the round button of the Quran's deep card is, so the lines have the whole width of the card and "860.4 MB" is not cut in two. A tap anywhere but the hearing opens its page.
 */
@Composable
internal fun ChosenReciterCard(reciter: Reciter, lines: List<String>, sample: SampleState, onSample: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // The target of the ring is taller than the line of the label, so it starts above the line by half the difference and the ring is level with the words.
    val labelLine = with(LocalDensity.current) { typography.label.lineHeight.toDp() }
    DeepCardSurface(modifier.fillMaxWidth().clip(CARD_SHAPE).clickable(role = Role.Button, onClick = onOpen)) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText("Your reciter", typography.label, color = colors.heroOrnament)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    ReciterPortrait(reciter, 56.dp, onDeep = true)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        NameText(reciter.name, typography.entry, color = colors.onHero)
                        lines.forEach { ReciterLine(it, colors.heroQuiet) }
                    }
                }
            }
            SampleButton(
                sample, reciter.name, onSample,
                Modifier.align(Alignment.TopEnd).padding(top = CARD_PADDING + (labelLine - PLAY_RING_TARGET) / 2, end = CARD_PADDING - PLAY_RING_ROOM),
                onDeep = true,
            )
        }
    }
}

/**
 * The voice of a page, on the card at the top of it: its face, its name and what the recording is, the hearing on a row of its own so its words stay on one line, and the choice of it. A voice
 * that is chosen says so with a tick, where the gold button that chooses it stood.
 */
@Composable
internal fun ReciterHero(reciter: Reciter, chosen: Boolean, sample: SampleState, onSample: () -> Unit, onChoose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    DeepCardSurface(modifier.fillMaxWidth().clip(CARD_SHAPE)) {
        Column(Modifier.fillMaxWidth().padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            if (isLargeText()) {
                // From large text the name has the width of the card: beside the portrait it had 170 dp at twice the size and "Mahmoud" broke in the middle ("Mahmou" over "d").
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    ReciterPortrait(reciter, 88.dp, onDeep = true)
                    HeroNames(reciter, Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    ReciterPortrait(reciter, 88.dp, onDeep = true)
                    HeroNames(reciter, Modifier.weight(1f))
                }
            }
            // The ring stands on the edge of the words above it: the row hands back the room the target gives the ring (there is no button where the voice cannot be heard here).
            // The caption promises a tap too. One parent action avoids an inert caption and nested button actions.
            val sampleAction = if (sample == SampleState.Unavailable) Modifier else Modifier
                .fillMaxWidth().offset(x = -PLAY_RING_ROOM)
                .clickable(enabled = sample !is SampleState.Getting, role = Role.Button, onClick = onSample)
                .semantics(mergeDescendants = true) { contentDescription = sampleDescription(sample, reciter.name) }
            Row(sampleAction, verticalAlignment = Alignment.CenterVertically) {
                SampleMark(sample, onDeep = true)
                QuranText(sampleWords(sample), typography.label, color = colors.onHero)
            }
            if (chosen) {
                // The gold button turns into its outline with a tick: the card keeps its size, and what was an action is now a fact.
                Row(
                    Modifier.fillMaxWidth().heightIn(min = CHOICE_HEIGHT).border(CHOSEN_OUTLINE, colors.heroOrnament, CircleShape),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
                ) {
                    LucideIcon(LucideIcons.Check, colors.heroOrnament, size = TICK_SIZE)
                    QuranText("This is your reciter", typography.label.copy(fontWeight = FontWeight.SemiBold), color = colors.heroOrnament)
                }
            } else {
                HeroPill("Use this reciter", onChoose, Modifier.fillMaxWidth())
            }
        }
    }
}

// The name of a voice on the card of its page, with what the recording is under it.
@Composable
private fun HeroNames(reciter: Reciter, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        NameText(reciter.name, QuranTheme.typography.entry, color = QuranTheme.colors.onHero)
        ReciterLine(reciter.listLine(), QuranTheme.colors.heroQuiet)
    }
}

// A line under a name. A source writes the riwaya and the style with a dash between them ("Rewayat Hafs A'n Assem - Murattal"): each is a line of its own, where the dash would have ended a line.
// Each line is set with no word alone at its end, so "860.4 MB" is not cut in two on a narrow phone. A screen reader and a test see the line as it was made.
@Composable
internal fun ReciterLine(text: String, color: Color) {
    Box(Modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        QuranText(text.split(" - ").joinToString("\n") { noWidow(it) }, QuranTheme.typography.caption, color = color)
    }
}

private fun sampleWords(sample: SampleState): String = when (sample) {
    SampleState.Ready -> "Hear a short recitation"
    is SampleState.Getting -> "Getting it"
    SampleState.Playing -> "Playing, tap to stop"
    is SampleState.Problem -> sample.words
    SampleState.Unavailable -> "Its recording is not on this phone"
}

private val CARD_SHAPE = RoundedCornerShape(20.dp)
// The thin frame of the card is 8 dp inside its edge, so the content stands 12 dp inside the frame.
private val CARD_PADDING = 20.dp
// The height of the gold button, so the card keeps its size whether the voice is chosen or not.
private val CHOICE_HEIGHT = 48.dp
private val TICK_SIZE = 18.dp
private val CHOSEN_OUTLINE = 1.5.dp
