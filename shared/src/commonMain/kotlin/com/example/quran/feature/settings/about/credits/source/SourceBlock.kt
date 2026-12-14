package com.example.quran.feature.settings.about.credits.source

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.design.theme.QuranTheme

/**
 * A group of the credits page: what was taken (the Quran text, the recitations, the pictures), under the hairline and the gold label that every part of a page has ([PageSection], a heading
 * for a screen reader too). Its blocks are set apart by room, not by lines, so the page reads as groups of people and not as a wall of rules.
 */
@Composable
fun CreditGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    // The page column leaves 16 dp between its children and the blocks of a group are 32 dp apart; 32 dp more above the hairline makes a group stand apart from the one above it (48 dp), more than two blocks do.
    PageSection(title, Modifier.padding(top = Spacing.xxl)) {
        Column(Modifier.fillMaxWidth().padding(top = Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xxl), content = content)
    }
}

/**
 * One source of the credits page, in the order a reader cares about: **who** (the name, an entry in the serif so the sources can be found by running an eye down the page), **thank you** (in the
 * size of the text, because it is the point of the page and not fine print), **what was taken** and by whom made (the caption lines), **the terms** (short, with the long text behind a
 * tap) and **where** (a link). [extra] is for what a block needs between the terms and the link (a list of translators, say). The words of the
 * thanks come from `thanksWords`, so this page and the sheet after a download cannot say different things.
 */
@Composable
fun SourceBlock(
    name: String,
    thanks: String?,
    facts: List<String>,
    terms: CreditNotice? = null,
    address: String? = null,
    linkLabel: String? = null,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        // Every line of the credits keeps its last two words together and never breaks after the hyphen of a name ("Al-Husary", "Indo-Pak").
        NameText(name, typography.entry, modifier = Modifier.semantics { heading() }, noWidow = true)
        if (thanks != null) NameText(thanks, typography.body, noWidow = true)
        facts.forEach { NameText(it, typography.caption, color = colors.textSecondary, noWidow = true) }
        if (terms != null) {
            if (terms.long == null) NameText(terms.short, typography.caption, color = colors.textSecondary, noWidow = true)
            else ExplainedText(terms.short, unwrapParagraphs(terms.long), moreLabel = terms.moreLabel, lessLabel = terms.lessLabel, textStyle = typography.caption, shortColor = colors.textSecondary)
        }
        extra()
        if (address != null) {
            if (linkLabel == null) LinkText(address) else InspectableLink(address, linkLabel)
        }
    }
}
