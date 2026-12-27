package com.example.quran.feature.translation

import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.language.Words
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.SettingRow
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.*
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.language.words.TranslationsChooseText
import com.example.quran.core.settings.*

@Composable
internal fun LanguageList(
    index: LanguageIndex,
    settings: ReadingSettings,
    position: LazyListState,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (String) -> Unit,
    onArabicOnly: () -> Unit,
) {
    // A reader who chose a language for the app is offered the translations in it first, otherwise those in the language of the phone.
    val code = Words.language.takeIf { it != InterfaceLanguage.English }?.tag ?: Locale.current.language
    val matches = remember(index, query) { index.search(query) }
    val suggested = matches.firstOrNull { it.matchesDevice(code) }
    val (local, remote) = matches.filterNot { it == suggested }.partition { it.offline }
    val selected = settings.primaryTranslation
    val showArabic = TranslationsChooseText.arabicOnly.contains(query.trim(), ignoreCase = true)
    val showAids = index.aids.isNotEmpty() && AIDS.contains(query.trim(), ignoreCase = true)
    Column {
        SearchField(query, onQuery, hint = TranslationsChooseText.search, shortHint = SharedPagesText.search)
        LazyColumn(Modifier.fillMaxWidth(), state = position) {
            if (showArabic) {
                item("arabic") {
                    ChoiceRow(TranslationsChooseText.arabicOnly, settings.translationId == null, onArabicOnly)
                    HairlineDivider()
                }
            }
            if (showAids) item("aids") {
                val active = index.aids.filter { it.choice.id in settings.shownTranslationIds }
                SettingRow(AIDS, { onOpen(AIDS) }, value = if (active.isEmpty()) SharedStatesText.off else active.joinToString { it.choice.languageName })
                HairlineDivider()
            }
            if (suggested != null) section(TranslationsChooseText.deviceLanguage, listOf(suggested), selected, onOpen)
            section(TranslationsChooseText.offline, local, selected, onOpen)
            section(TranslationsChooseText.toDownload, remote, selected, onOpen)
            if (matches.isEmpty() && !showAids && !showArabic) item("empty") {
                QuranText(TranslationsChooseText.noMatch, QuranTheme.typography.body,
                    Modifier.padding(vertical = Spacing.xl), color = QuranTheme.colors.textSecondary)
            }
        }
    }
}

private fun LazyListScope.section(title: String, languages: List<Language>, selected: String?, open: (String) -> Unit) {
    if (languages.isEmpty()) return
    item("heading:$title") { SectionLabel(title) }
    items(languages, key = { it.name }) { language ->
        val chosen = language.editions.firstOrNull { it.choice.id == selected }
        val status = when {
            chosen != null -> TranslationsChooseText.selected
            language.offline -> TranslationsChooseText.offline
            else -> TranslationsChooseText.downloadNeeded
        }
        MenuRow(language.shownName, language.summary(chosen), { open(language.name) }, Modifier.semantics { stateDescription = status }, preview = {
            if (chosen != null) LucideIcon(LucideIcons.Check, QuranTheme.colors.accent, size = IconSize.regular)
            else if (!language.offline) LucideIcon(LucideIcons.Download, QuranTheme.colors.textSecondary, size = IconSize.inline)
        })
        HairlineDivider()
    }
}

@Composable
internal fun SectionLabel(title: String) {
    QuranText(title, QuranTheme.typography.label,
        Modifier.padding(top = Spacing.l, bottom = Spacing.xs).semantics { heading() },
        color = QuranTheme.colors.ornamentText)
}
