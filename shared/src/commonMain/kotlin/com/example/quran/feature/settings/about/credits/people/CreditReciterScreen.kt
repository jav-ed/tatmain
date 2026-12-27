package com.example.quran.feature.settings.about.credits.people

import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.feature.settings.about.credits.rememberCreditTree
import com.example.quran.feature.settings.about.credits.CreditsLoading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.credits.tree.ReciterCredit
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.PortraitRow
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.PhotographFace
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.feature.settings.about.credits.source.CreditGroup
import com.example.quran.feature.settings.about.credits.source.SourceBlock

/**
 * The credits of one reciter, the third level of the tree (Project_Manag/Docs/Thanks/credits_Tree.md), reached from the recitations and from the photographs. "The voice" says who shares the
 * recording and thanks them with the sentence of the install sheet; "The photograph" lists each photograph with its photographer and licence and opens the credit of that one. A reciter
 * without a photograph says so plainly: the app shows its mark in the place.
 */
@Composable
fun CreditReciterScreen(translations: List<TranslationChoice>, reciterId: String, onPhotograph: (PictureCredit) -> Unit, onBack: () -> Unit) {
    val tree = rememberCreditTree(translations)
    if (tree == null) { CreditsLoading(onBack); return }
    val credit = tree.reciter(reciterId)
    PageScaffold(title = SettingsAboutThanksText.credits, onBack = onBack) {
        ReciterHead(credit)
        CreditGroup(SettingsAboutThanksText.theVoice) {
            credit.voices.forEach { block ->
                val entry = block.entry
                SourceBlock(entry.name, block.thanks, entry.facts, entry.notice, entry.address)
            }
        }
        CreditGroup(if (credit.photographs.size > 1) SettingsAboutThanksText.thePhotographs else SettingsAboutThanksText.thePhotograph) {
            if (credit.photographs.isEmpty()) {
                NameText(SettingsAboutThanksText.noPhotograph, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary, noWidow = true)
            } else {
                Column { credit.photographs.forEach { PhotographRow(it) { onPhotograph(it) } } }
            }
        }
    }
}

@Composable
private fun ReciterHead(credit: ReciterCredit) {
    val typography = QuranTheme.typography
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        ReciterPortrait(credit.reciter, HEAD_FACE)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            NameText(credit.reciter.name, typography.title, Modifier.semantics { heading() })
            credit.reciter.details.recitation?.let { NameText(it, typography.caption, color = QuranTheme.colors.textSecondary) }
        }
    }
}

@Composable
private fun PhotographRow(credit: PictureCredit, onClick: () -> Unit) {
    Column {
        PortraitRow(PlayerRecitersText.photographer(credit.author), onClick, portrait = { PhotographFace(credit, it) }) {
            NoWidowText(credit.licence, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
        HairlineDivider()
    }
}

private val HEAD_FACE = 84.dp
