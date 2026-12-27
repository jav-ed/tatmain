package com.example.quran.feature.surahlist.search.start

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.parts.RowLabels
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SurahsListText

/**
 * What the search understands, one example for each way, shown until the reader has searched once: a tap puts the example into the field, so the reader learns the way by using it.
 * A word of a translation is offered only when a translation is installed to be searched ([translationReady]).
 */
@Composable
internal fun SearchExamples(translationReady: Boolean, onChoose: (String) -> Unit) {
    val examples = listOfNotNull(
        "2:34" to SurahsListText.exampleNumbers,
        "kahf" to SurahsListText.exampleName,
        "juz 5" to SurahsListText.exampleJuz,
        ("mercy" to SurahsListText.exampleWord).takeIf { translationReady },
    )
    Column(Modifier.fillMaxWidth()) {
        StartHead(SurahsListText.tryTyping)
        examples.forEach { (query, meaning) ->
            Example(query, meaning, onClick = { onChoose(query) })
            HairlineDivider()
        }
        QuranText(SurahsListText.arabicToo, QuranTheme.typography.caption, Modifier.padding(top = Spacing.m), color = QuranTheme.colors.textSecondary)
    }
}

@Composable
private fun Example(query: String, meaning: String, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        RowLabels(Modifier.weight(1f)) {
            QuranText(query, typography.body.copy(fontWeight = FontWeight.SemiBold))
            QuranText(meaning, typography.caption, color = colors.textSecondary)
        }
        // The arrow toward the field, which stands above: this is not a page to go to.
        LucideIcon(LucideIcons.ArrowUpLeft, colors.ornament, size = IconSize.regular)
    }
}
