package com.example.quran.feature.surahlist.search.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPlacesText

/**
 * The surah that the results under it are from, said once over them as a book's index does, so each result says only its number (2:34). [count] is how many of them there are, or null while the list
 * is cut short, when a number would be wrong.
 */
@Composable
internal fun SurahHeading(name: String, count: Int?) {
    val colors = QuranTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide).padding(top = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            QuranText(name, QuranTheme.typography.entry, Modifier.weight(1f).alignByBaseline())
            if (count != null) QuranText(SharedPlacesText.ayatCount(count), QuranTheme.typography.caption, Modifier.alignByBaseline(), color = colors.textSecondary)
        }
        HairlineDivider(color = colors.text)
    }
}
