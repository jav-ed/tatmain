package com.example.quran.feature.personal.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.cards.HeroPill
import com.example.quran.core.design.components.cards.HeroQuiet
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The deep card on top of the reading goal: what to read today in the voice of the app, and under it the gold button that marks it as read and the quiet one that opens the
 * reader there. [label] is the small gold line above (null when the card only says a sentence, like the end of a goal), [line] and [note] are quiet lines under the headline.
 * The card is the one deep thing of the page, so the eye goes to the portion first.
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
    DeepCardSurface(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            if (label != null) QuranText(label, typography.label, color = colors.heroOrnament)
            // A portion across two surahs is long, so the headline is allowed a second line before anything is cut. Inside one surah the headline is its name and the ayat are in [line].
            QuranText(headline, if (label != null) typography.entry.copy(fontSize = 30.sp, lineHeight = 36.sp) else typography.entry, color = colors.onHero)
            if (line != null) QuranText(line, typography.caption, color = colors.heroQuiet)
            if (note != null) QuranText(note, typography.body, color = colors.heroOrnament)
            Column(Modifier.padding(top = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                HeroPill(primary, onPrimary)
                // The words of the quiet button begin where the words of the card begin: it is pulled back by its room, as a text button at the start of a column is.
                if (secondary != null) HeroQuiet(secondary, onSecondary, Modifier.offset(x = -Spacing.m))
            }
        }
    }
}
