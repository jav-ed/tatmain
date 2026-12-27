package com.example.quran.feature.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.language.words.ReaderPageText

/**
 * Shown over the bottom of the reader while the player recites another surah than the one on screen: it says which one plays and has two ways on, "Recite this one instead" (stops the other and
 * recites this one from the ayah at the top of the screen, [onSwitch]) and a way to the one that plays ([showLabel], [onShow], feature A20). The player keeps playing the other surah until the reader chooses.
 */
@Composable
fun SwitchSurahBanner(playingName: String, thisName: String, showLabel: String, onSwitch: () -> Unit, onShow: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val shape = ControlStyle.card
    Column(
        modifier = modifier
            .widthIn(max = Spacing.readingColumn)
            .fillMaxWidth()
            .padding(Spacing.m)
            .paper(shape)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalAlignment = Alignment.Start,
    ) {
        QuranText(ReaderPageText.beingRecited(playingName), typography.caption, color = colors.textSecondary, modifier = Modifier.padding(top = Spacing.xs))
        // At a large text size the two do not fit side by side without breaking words ("Recite Al-" / "Kahf instead"), so they stand one under the other.
        if (LocalDensity.current.fontScale > STACK_FROM_TEXT_SCALE) {
            Action(ReaderPageText.reciteInstead(thisName), onSwitch, Modifier.fillMaxWidth())
            Action(showLabel, onShow, Modifier.fillMaxWidth())
        } else {
            // The change of recitation takes the room it needs and the way to the playing ayah stands at the end, as short as its words are.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                Action(ReaderPageText.reciteInstead(thisName), onSwitch, Modifier.weight(1f))
                Action(showLabel, onShow, Modifier.widthIn(max = SHOW_MAX_WIDTH))
            }
        }
    }
}

// One of the two ways on: words in the accent on a touch area of at least 48 dp, which wrap when the text is large.
@Composable
private fun Action(label: String, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier.heightIn(min = Spacing.touchTarget).clip(ControlStyle.compact).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.CenterStart) {
        QuranText(label, QuranTheme.typography.body, color = QuranTheme.colors.accent)
    }
}

// The way to the playing ayah stays short whatever the text size, so the other action keeps most of the row.
private val SHOW_MAX_WIDTH = 140.dp

// From this text scale on the two actions are stacked (measured 2026-10-30: at 2.0 the side-by-side row broke "Al-Kahf" over two lines and took three).
private const val STACK_FROM_TEXT_SCALE = 1.3f
