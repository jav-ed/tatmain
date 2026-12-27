package com.example.quran.feature.settings.about.credits.kinds

import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.feature.settings.about.credits.people.ReciterCreditRow
import com.example.quran.feature.settings.about.credits.rememberCreditTree
import com.example.quran.feature.settings.about.credits.CreditsLoading
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.quran.core.credits.tree.CreditPart
import com.example.quran.core.credits.tree.ReciterCredit
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.pages.PageSectionHead
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.feature.settings.about.credits.source.LinkText
import com.example.quran.feature.settings.about.credits.source.SourceBlock
import com.example.quran.feature.settings.about.credits.source.TranslatorList
import com.example.quran.feature.settings.about.credits.source.linkLabelOf

/**
 * One kind of the credits (the Quran text, the recitations, the photographs ...), a level under [SourcesScreen] in the tree (Project_Manag/Docs/Thanks/credits_Tree.md). A kind shows its parts in the order the
 * tree gives: the source blocks on the page itself, a list of reciters with a row each that opens that reciter's credits. A list long enough to get lost in ([SEARCH_FROM] rows and more) has a search.
 * A page is a lazy list, so the hundred reciters are not all built at once.
 */
@Composable
fun CreditCategoryScreen(translations: List<TranslationChoice>, categoryId: String, onReciter: (String) -> Unit, onBack: () -> Unit) {
    val tree = rememberCreditTree(translations)
    if (tree == null) { CreditsLoading(onBack); return }
    val category = tree.category(categoryId)
    // What the reader typed survives a turn of the phone.
    var query by rememberSaveable { mutableStateOf("") }
    val searchable = category.parts.filterIsInstance<CreditPart.ReciterList>().sumOf { it.rows.size } >= SEARCH_FROM
    LazyPageScaffold(title = category.title, onBack = onBack) {
        category.intro?.let { intro ->
            item(key = "intro") { NameText(intro, QuranTheme.typography.body, Modifier.padding(bottom = Spacing.l), color = QuranTheme.colors.textSecondary, noWidow = true) }
        }
        if (searchable) item(key = "search") { SearchField(query, { query = it }, hint = SettingsAboutThanksText.searchReciters, modifier = Modifier.padding(bottom = Spacing.s)) }
        category.parts.forEachIndexed { index, part ->
            when (part) {
                is CreditPart.Blocks -> blockItems(index, part)
                is CreditPart.ReciterList -> reciterItems(index, part, query, onReciter)
            }
        }
    }
}

// The blocks stand 32 dp apart, like the sources of the old page: room, not lines, sets them apart.
private fun LazyListScope.blockItems(index: Int, part: CreditPart.Blocks) {
    part.label?.let { label -> item(key = "label:$index") { PageSectionHead(label, Modifier.padding(top = Spacing.xl, bottom = Spacing.m)) } }
    items(part.blocks, key = { "block:${it.entry.id}" }) { block ->
        val entry = block.entry
        Column(Modifier.padding(bottom = Spacing.xxl)) {
            SourceBlock(
                entry.name, block.thanks, entry.facts, entry.notice, entry.address,
                linkLabel = linkLabelOf(entry),
            ) {
                if (entry.translations.isNotEmpty()) TranslatorList(entry.translations)
            }
        }
    }
}

private fun LazyListScope.reciterItems(index: Int, part: CreditPart.ReciterList, query: String, onReciter: (String) -> Unit) {
    val rows = part.rows.filter { it.matches(query) }
    part.label?.let { label -> item(key = "label:$index") { PageSectionHead(label, Modifier.padding(top = Spacing.xl, bottom = Spacing.s)) } }
    if (rows.isEmpty()) item(key = "none:$index") { NameText(DownloadsPageText.nothingFits, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary) }
    items(rows, key = { "reciter:$index:${it.id}" }) { row ->
        Column {
            ReciterCreditRow(row, row.caption(part.shows)) { onReciter(row.id) }
            HairlineDivider()
        }
    }
    part.note?.let { note -> item(key = "note:$index") { NameText(note, QuranTheme.typography.caption, Modifier.padding(vertical = Spacing.l), color = QuranTheme.colors.textSecondary, noWidow = true) } }
    part.address?.let { address -> item(key = "address:$index") { LinkText(address) } }
}

/** A name matches what was typed when the letters agree, whatever the case, the hyphens and the spaces: "alnufais" finds "Ahmad Al-Nufais". */
private fun ReciterCredit.matches(query: String): Boolean = reciter.name.lettersOnly().contains(query.lettersOnly())

private fun String.lettersOnly() = lowercase().filter { it.isLetterOrDigit() }

/** From this many reciters in a kind the page has a search. */
private const val SEARCH_FROM = 12
