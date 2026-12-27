package com.example.quran.feature.settings.about.credits

import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.credits.tree.Gift
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.feature.settings.about.credits.olive.OlivePage
import com.example.quran.feature.settings.about.credits.source.SourceBlock
import com.example.quran.feature.settings.about.credits.source.TranslatorList
import com.example.quran.feature.settings.about.credits.source.linkLabelOf

/**
 * One giver of the thanks page, under the leaves of the same tree: the name, the thanks with the du'a once, and what they gave. A long list (the reciters, the readings in many languages) is a
 * row that opens the page of its kind, so this page stays short.
 */
@Composable
fun GiverScreen(translations: List<TranslationChoice>, giverId: String, onKind: (String) -> Unit, onBack: () -> Unit) {
    val tree = rememberCreditTree(translations)
    if (tree == null) { UnderTheLeaves(onBack) { LoadingBanner(SettingsAboutThanksText.gathering) }; return }
    val giver = tree.giver(giverId)
    val typography = QuranTheme.typography
    UnderTheLeaves(onBack) {
        // A name of one word ("QuranWBW.com") takes the largest size that keeps it whole on its line; one of several words breaks between them.
        val large = typography.brand.copy(fontSize = 50.sp, lineHeight = 54.sp)
        if (' ' !in giver.name) FitText(giver.name, large, Modifier.semantics { heading() })
        else NameText(giver.name, typography.brand.copy(fontSize = 34.sp, lineHeight = 38.sp), Modifier.semantics { heading() }, noWidow = true)
        NameText(giver.provider.thanks, typography.compactEntry, Modifier.padding(top = Spacing.m, bottom = Spacing.xl), noWidow = true)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
            giver.gifts.forEach { gift ->
                HairlineDivider()
                when (gift) {
                    is Gift.Block -> SourceBlock(gift.entry.name, thanks = null, gift.entry.facts, gift.entry.notice, gift.entry.address, linkLabelOf(gift.entry)) {
                        if (gift.entry.translations.isNotEmpty()) TranslatorList(gift.entry.translations)
                    }
                    is Gift.Kind -> MenuRow(gift.title, gift.summary, { onKind(gift.categoryId) }, titleStyle = typography.entry)
                }
            }
        }
    }
}

@Composable
private fun UnderTheLeaves(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) = OlivePage(
    title = SharedPagesText.thanks, onBack = onBack, closes = false, paleFor = { LEAVES * .6f },
    paint = { tree, drift ->
        with(tree) {
            crown(crownTop = size.height * .37f + drift, zoom = 2.15f, center = .69f)
            veil(.5f, until = size.height * .12f, gone = size.height * .5f)
            fade(from = size.height * .45f, to = size.height * .97f)
        }
    },
    head = { Spacer(Modifier.height(LEAVES)) },
    content = content,
)

private val LEAVES = 230.dp
