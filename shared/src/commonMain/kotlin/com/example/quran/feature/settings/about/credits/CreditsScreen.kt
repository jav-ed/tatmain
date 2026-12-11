package com.example.quran.feature.settings.about.credits

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.TranslationChoice

/**
 * Where everything in the app comes from and what the licenses ask (feature SD7), the top of the tree of the credits (Project_Manag/Docs/Thanks/credits_Tree.md). The licenses require the credit,
 * and the reader deserves to know whose work this is. The statements are the ones recorded in Project_Manag/Docs/Assets (checked against each source), our own words around the sources' own
 * names. The inventory in core/credits owns these facts, the tree in core/credits/tree arranges them and this view owns the layout. The Quran text and its translations are never shown on these
 * pages, only where they come from.
 *
 * The page opens on the deep card with the thanks to everyone ([NameCard]), then lists the kinds of what was taken, one row each (text, recitations, photographs, adhan voices, fonts, prayer
 * times, software). A kind opens its own page, see [com.example.quran.feature.settings.about.credits.CreditCategoryScreen]. Under the rows stands what the name means ([NameMeaning]). The look and why:
 * Project_Manag/Docs/Design/Navigation/credits_Privacy_Page.md and Project_Manag/Docs/Thanks/target_Spec.md.
 */
@Composable
fun CreditsScreen(translations: List<TranslationChoice>, arabicName: String?, onOpenAyah: (AyahRef) -> Unit, onOpenCategory: (String) -> Unit, onBack: () -> Unit) {
    val tree = rememberCreditTree(translations)
    if (tree == null) { CreditsLoading(onBack); return }
    PageScaffold(title = CREDITS_TITLE, onBack = onBack) {
        // A plain thank you to all: the du'a is made only for an Islamic institution (Project_Manag/Docs/Brand/thanks_And_Dua.md), and this line also reaches people and companies.
        NameCard(arabicName, thanks = "Thank you to everyone whose work is in this app.")
        PageSection("What is in the app") {
            tree.categories.forEach { category ->
                val quran = hasQuranMark(category.id)
                MenuRow(category.title, category.summary, { onOpenCategory(category.id) }, icon = if (quran) null else categoryIcon(category.id), mark = if (quran) { { QuranMark() } } else null)
                HairlineDivider()
            }
        }
        NameMeaning(onOpenAyah)
    }
}
