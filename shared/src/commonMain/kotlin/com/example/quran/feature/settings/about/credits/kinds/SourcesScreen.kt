package com.example.quran.feature.settings.about.credits.kinds

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.feature.settings.about.credits.CreditsLoading
import com.example.quran.feature.settings.about.credits.SOURCES_TITLE
import com.example.quran.feature.settings.about.credits.rememberCreditTree

/**
 * Where everything in the app comes from and what the licenses ask (feature SD7), by kind, one row each (text, recitations, readings, photographs, adhan voices, fonts, prayer times, software). The
 * licenses require the credit, and the reader deserves to know whose work this is. The statements are the ones recorded in Project_Manag/Docs/Assets (checked against each source), our own
 * words around the sources' own names. The inventory in core/credits owns these facts, the tree in core/credits/tree arranges them and this view owns the layout. The Quran text and its
 * translations are never shown on these pages, only where they come from. What the name of the app means stands at the foot, after everyone else ([NameCard], [NameMeaning]).
 */
@Composable
fun SourcesScreen(translations: List<TranslationChoice>, arabicName: String?, onOpenAyah: (AyahRef) -> Unit, onOpenCategory: (String) -> Unit, onBack: () -> Unit) {
    val tree = rememberCreditTree(translations)
    if (tree == null) { CreditsLoading(onBack); return }
    PageScaffold(title = SOURCES_TITLE, onBack = onBack) {
        // A plain thank you to all: the du'a is made only for an Islamic institution (Project_Manag/Docs/Brand/thanks_And_Dua.md), and this line also reaches people and companies.
        NoWidowText(SettingsAboutThanksText.toEveryone, QuranTheme.typography.entry, Modifier.padding(vertical = Spacing.s))
        Column {
            tree.categories.forEach { category ->
                val quran = hasQuranMark(category.id)
                HairlineDivider()
                MenuRow(category.title, category.summary, { onOpenCategory(category.id) }, icon = if (quran) null else categoryIcon(category.id), mark = if (quran) { { QuranMark() } } else null)
            }
        }
        NameCard(arabicName)
        NameMeaning(onOpenAyah)
    }
}
