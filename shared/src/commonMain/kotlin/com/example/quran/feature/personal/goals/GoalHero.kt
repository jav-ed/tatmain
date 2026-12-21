package com.example.quran.feature.personal.goals

import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The card on top of the reading goal: what to read today in the voice of the app, and under it the word that marks it as read and the quiet one that opens the
 * reader there. [label] is the small gold line above (null when the card only says a sentence, like the end of a goal), [line] and [note] are quiet lines under the headline.
 * It is the one card of the page, so the eye goes to the portion first.
 */
@Composable
internal fun GoalHero(
    headline: String,
    primary: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    line: String? = null,
    note: String? = null,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            if (label != null) QuranText(label, typography.label, color = colors.ornamentText)
            // A portion across two surahs is long, so the headline is allowed a second line before anything is cut. Inside one surah the headline is its name and the ayat are in [line].
            QuranText(headline, if (label != null) typography.title else typography.entry)
            if (line != null) QuranText(line, typography.caption, color = colors.textSecondary)
            if (note != null) QuranText(note, typography.body, color = colors.ornamentText)
            Column(Modifier.padding(top = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                PrimaryButton(primary, onPrimary, Modifier.fillMaxWidth())
                if (secondary != null) TextButton(secondary, onSecondary, atStart = true)
            }
        }
    }
}
