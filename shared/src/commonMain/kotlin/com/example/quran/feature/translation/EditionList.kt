package com.example.quran.feature.translation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.TranslationsChooseText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.rows.*
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.rowWords
import com.example.quran.core.settings.*

@Composable
internal fun EditionList(
    editions: List<Edition>,
    aids: Boolean,
    settings: ReadingSettings,
    downloads: DownloadCenter?,
    onPick: (String) -> Unit,
    onToggle: (String) -> Unit,
    onPack: (String) -> Unit,
) {
    val (local, remote) = editions.partition { it.installed }
    val shown = settings.shownTranslationIds
    val full = shown.size >= MAX_SHOWN_TRANSLATIONS
    val states = downloads?.states?.collectAsState()?.value
    LazyColumn(Modifier.fillMaxWidth()) {
        if (aids) item("explanation") {
            QuranText(if (full) TranslationsChooseText.full
                else TranslationsChooseText.aidAbout,
                QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
        if (local.isNotEmpty()) item("available") { SectionLabel(TranslationsChooseText.offline) }
        items(local, key = { it.choice.id }) { edition ->
            val choice = edition.choice
            val id = choice.id
            if (aids) {
                if (full && id !in shown) QuranText(choice.languageName, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
                else SwitchRow(choice.languageName, id in shown, { onToggle(id) })
            } else {
                ChoiceRow(choice.name, id == settings.primaryTranslation, { onPick(id) }) {
                    choice.version?.let { QuranText(choice.explained() + TranslationsChooseText.version(it), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
                }
            }
            HairlineDivider()
        }
        if (remote.isNotEmpty()) item("downloads") { SectionLabel(TranslationsChooseText.toDownload) }
        items(remote, key = { it.choice.id }) { edition ->
            val pack = checkNotNull(edition.pack) { "Missing download for ${edition.choice.id}" }
            val state = checkNotNull(states).getValue(pack.id)
            PackRow(
                title = if (aids) edition.choice.languageName else pack.title,
                line = pack.rowWords(state, builtIn = false),
                mark = state.mark(pack),
                progress = state.fraction(pack),
                action = if (state == PackState.NotYet) SharedActionsText.get else SharedActionsText.details,
                onAction = { onPack(pack.id) },
                onClick = { onPack(pack.id) },
            )
            HairlineDivider()
        }
    }
}

// Some texts explain a thousand ayat and more, others only a few places such as the letters that begin a surah, so the words do not promise more than there is.
private fun TranslationChoice.explained(): String = when {
    explanations == 0 -> ""
    explanations < MANY_EXPLANATIONS -> TranslationsChooseText.fewExplanations + " "
    else -> TranslationsChooseText.withExplanations + " "
}

private const val MANY_EXPLANATIONS = 100
