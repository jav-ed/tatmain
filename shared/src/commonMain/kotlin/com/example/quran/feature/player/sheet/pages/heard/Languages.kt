package com.example.quran.feature.player.sheet.pages.heard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.design.components.controls.selection.ActionChip
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.selection.ChoiceChips
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerHeardText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.TranslationsChooseText

/** The name of the page with every language, as the label over those at hand says it. */
val LANGUAGE: String get() = SharedPagesText.language

/** The languages this listener is likely to want ([TranslationVoices.atHand]) and the way to all of them. */
@Composable
internal fun LanguagesAtHand(choice: HeardChoice, onAll: () -> Unit) {
    val device = Locale.current.language
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(LANGUAGE, QuranTheme.typography.label, Modifier.semantics { heading() }, color = QuranTheme.colors.ornamentText)
        ChoiceChips {
            TranslationVoices.atHand(choice.voice, device, choice.used).forEach { other ->
                ChoiceChip(other.ownName, selected = choice.translated && other == choice.voice, waiting = !choice.translated && other == choice.voice, onClick = { choice.hear(other) })
            }
            ActionChip(PlayerHeardText.allLanguages(TranslationVoices.all.size), onAll)
        }
    }
}

/** Every language a translation is read in, listed as the written translations are and searched the same way: the name of the language, under it how its speakers call it and who reads. A choice is heard at once and leads back. */
@Composable
internal fun LanguagesPage(choice: HeardChoice, onChosen: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(query) { TranslationVoices.all.filter { it.answers(query) } }
    Column {
        SearchField(query, { query = it }, hint = PlayerHeardText.languageOrReader, shortHint = SharedPagesText.search)
        ChoiceRows(found) { voice ->
            ChoiceRow(voice.languageName, selected = choice.translated && voice == choice.voice, onClick = { choice.hear(voice); onChosen() }, titleStyle = QuranTheme.typography.body) {
                // The language stands first in its own script; the line itself still runs like the page's own words.
                QuranText(voice.inList, QuranTheme.typography.caption.copy(textDirection = TextDirection.Ltr), color = QuranTheme.colors.textSecondary)
            }
        }
        if (found.isEmpty()) QuranText(TranslationsChooseText.noMatch, QuranTheme.typography.body, Modifier.padding(vertical = Spacing.xl), color = QuranTheme.colors.textSecondary)
    }
}

private val TranslationVoice.inList: String get() = if (ownName == languageName) title else "$ownName · $title"

/** Every word that was typed is found in a name of the language, the reader or the translation. */
private fun TranslationVoice.answers(query: String): Boolean {
    val names = listOf(language, languageName, ownName, title, translation)
    return query.trim().split(' ').filter(String::isNotEmpty).all { word -> names.any { it.contains(word, ignoreCase = true) } }
}
