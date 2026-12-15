package com.example.quran.feature.settings.reading

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.RingButton
import com.example.quran.core.design.components.controls.RingMark
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.isTransliteration
import com.example.quran.core.settings.MAX_SHOWN_TRANSLATIONS
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.shownTranslationIds
import com.example.quran.core.settings.withTranslationAdded
import com.example.quran.core.settings.withTranslationMovedUp
import com.example.quran.core.settings.withTranslationRemoved

/**
 * Several translations under the Arabic (feature R7): the ones shown in the order they are shown, each with a ring that moves it up and one that takes it away, and the translations that can
 * still be added, as rows with a plus in a ring (an answer that adds is not a choice among several, so it has no chosen ring). Nothing is offered while no translation is chosen, because
 * the more ones hang on the chosen one. The first one in the order is the translation of the picker above, so moving the second one up changes the picker too.
 */
@Composable
fun MoreTranslations(settings: ReadingSettings, translations: List<TranslationChoice>, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    if (settings.translationId == null) return
    val typography = QuranTheme.typography
    val colors = QuranTheme.colors
    val shown = settings.shownTranslationIds
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        if (shown.size > 1) {
            Column {
                QuranText("Shown under the Arabic, in this order", typography.caption, color = colors.textSecondary)
                shown.forEachIndexed { index, id ->
                    val label = translations.first { it.id == id }.label
                    if (index > 0) HairlineDivider()
                    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight), verticalAlignment = Alignment.CenterVertically) {
                        QuranText("${index + 1}. $label", typography.body, modifier = Modifier.weight(1f))
                        if (index > 0) RingButton(LucideIcons.ChevronUp, "Move $label up", { onChange { it.withTranslationMovedUp(id) } })
                        RingButton(LucideIcons.X, "Remove $label", { onChange { it.withTranslationRemoved(id) } }, atEnd = true)
                    }
                }
            }
        }
        val addable = translations.filter { it.id !in shown && !it.id.isTransliteration() }
        if (shown.size < MAX_SHOWN_TRANSLATIONS && addable.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText("Also show under the Arabic", typography.label, color = colors.ornamentText, modifier = Modifier.semantics { heading() })
                Column {
                    addable.forEachIndexed { index, choice ->
                        if (index > 0) HairlineDivider()
                        AddRow(choice.label) { onChange { it.withTranslationAdded(choice.id) } }
                    }
                }
            }
        } else if (shown.size >= MAX_SHOWN_TRANSLATIONS) {
            QuranText("Three translations is the most under the Arabic. Remove one to add another.", typography.caption, color = colors.textSecondary)
        }
    }
}

// A translation that can be added: its name, and a plus in a quiet ring at the end. The whole row is the target of the tap.
@Composable
private fun AddRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Also show under the Arabic", role = Role.Button, onClick = onClick).heightIn(min = Spacing.controlHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        QuranText(label, QuranTheme.typography.body, modifier = Modifier.weight(1f))
        RingMark { LucideIcon(LucideIcons.Plus, QuranTheme.colors.text, size = IconSize.small) }
    }
}
