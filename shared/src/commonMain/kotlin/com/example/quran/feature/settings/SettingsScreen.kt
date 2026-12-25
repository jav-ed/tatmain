package com.example.quran.feature.settings

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SettingsIndexText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.SettingsPaper
import com.example.quran.core.design.components.pages.PageSectionHead
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.AppIcons
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.icon.AppIconHost

/** One directory for browsing and searching. Each result keeps the same target, summary and control as its original row. */
@Composable
fun SettingsScreen(
    appIcons: AppIcons?,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    /** What the calendar row says of the reader's choices ("Hijri first · Umm al-Qura"), made where the features are wired together, as features do not import each other. */
    calendarSummary: String,
    /** What the home row says of the reader's choices ("Dunes by the hour · 3 slides"), made where the features are wired together. */
    homeSummary: String,
    homePreview: @Composable (Modifier) -> Unit,
    prayerSummary: String,
    /** What the call to prayer row says ("Off", the prayers that are on), made where the features are wired together; null exactly where [SettingsLinks.openCall] is null. */
    callSummary: String?,
    links: SettingsLinks,
    onBack: () -> Unit,
    /** The mark or picture of the chosen reciter, drawn by the reciters feature and handed in, as features do not import each other. */
    reciterPreview: @Composable () -> Unit,
    /** Writes a choice made on this page itself, a switch. */
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val homeState = rememberSaveableStateHolder()
    val terms = query.trim().lowercase().split(WHITESPACE).filter { it.isNotEmpty() }

    AppIconHost(appIcons) { icon, onOpenIcon ->
        val groups = settingsIndex(settings, translations, homeSummary, prayerSummary, calendarSummary, callSummary, links, icon, onOpenIcon)
        PageScaffold(title = SharedPagesText.settings, onBack = onBack, decoration = { SettingsPaper() }) {
            SearchField(query, { query = it }, hint = SettingsIndexText.searchHint, shortHint = SharedPagesText.search)
            var count = 0
            groups.forEach { group ->
                // A whole section name is useful, but a search for prayer should not also return Calendar.
                val matches = if (group.title?.equals(query.trim(), ignoreCase = true) == true) group.rows else group.rows.filter { it.matches(terms) }
                if (matches.isEmpty()) return@forEach
                count += matches.size
                key(group.title) {
                    Column(Modifier.fillMaxWidth()) {
                        group.title?.let { PageSectionHead(it, Modifier.padding(bottom = Spacing.xs)) }
                        matches.forEach { row ->
                            key(row.title) {
                                val open = {
                                    focus.clearFocus()
                                    checkNotNull(row.open) { "Missing destination for " + row.title }.invoke()
                                }
                                when (row.kind) {
                                    RowKind.Home -> homeState.SaveableStateProvider("home") {
                                        HomeSceneRow(row.title, row.summary, open, homePreview)
                                    }
                                    RowKind.Play -> SwitchRow(
                                        row.title, settings.playOnSurahRows, { enabled -> onChange { it.copy(playOnSurahRows = enabled) } },
                                        description = row.summary,
                                    )
                                    RowKind.AllReading -> TextButton(row.title, open, Modifier.heightIn(min = Spacing.touchTarget), atStart = true)
                                    RowKind.Link -> SettingsLinkRow(row, open, reciterPreview)
                                }
                            }
                        }
                    }
                }
            }
            if (count == 0) {
                QuranText(SettingsIndexText.noMatch, QuranTheme.typography.entry)
                TextButton(SettingsIndexText.showAll, { query = ""; focus.clearFocus() }, atStart = true)
            }
        }
    }
}

private val WHITESPACE = Regex("\\s+")
