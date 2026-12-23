package com.example.quran.feature.player.sheet.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** What the listener chose to hear (feature A14) and how it is changed. The player is given none where the platform cannot play a translation. */
class HeardChoice(val listenTo: ListenTo, val voice: TranslationVoice, val onChange: (ListenTo, TranslationVoice) -> Unit)

/** The name of the page where it is chosen, and of the row that opens it. */
const val WHAT_YOU_HEAR = "What you hear"

/** The choice in a few words, for the line under the reciter and the row in Options. [ListenTo.Arabic] names what can be had, so the way to another language is found. */
internal fun HeardChoice.inWords(): String = words(listenTo, voice).let { if (listenTo == ListenTo.Arabic) "Hear a translation" else it }

private fun words(choice: ListenTo, voice: TranslationVoice): String = when (choice) {
    ListenTo.Arabic -> "Arabic"
    ListenTo.Both -> "Arabic, then ${voice.language}"
    ListenTo.Translation -> "Only ${voice.language}"
}

/**
 * What is heard, and in which language: the recitation, each ayah and then its translation, or the translation alone. A choice is heard at once, from the ayah that plays, so no sample is needed. Choosing a
 * language while only Arabic is heard turns the translation on: nobody picks a language not to hear it.
 */
@Composable
internal fun HeardPage(state: PlayerState.Playing, choice: HeardChoice) {
    val colors = QuranTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            UnderlineTabs(ListenTo.entries.map { words(it, choice.voice) }, choice.listenTo.ordinal, { choice.onChange(ListenTo.entries[it], choice.voice) })
            QuranText(state.note ?: explained(choice.listenTo), QuranTheme.typography.caption, color = colors.textSecondary)
        }
        Column {
            QuranText("Language", QuranTheme.typography.label, Modifier.semantics { heading() }, color = colors.ornamentText)
            ChoiceRows(TranslationVoices.all) { voice ->
                ChoiceRow(voice.ownName, selected = choice.listenTo != ListenTo.Arabic && voice == choice.voice, titleStyle = QuranTheme.typography.entry, onClick = {
                    choice.onChange(if (choice.listenTo == ListenTo.Arabic) ListenTo.Both else choice.listenTo, voice)
                }) {
                    QuranText("${voice.reader} reads ${voice.translation}", QuranTheme.typography.caption, color = colors.textSecondary)
                }
            }
        }
    }
}

private fun explained(choice: ListenTo): String = when (choice) {
    ListenTo.Arabic -> "The recitation alone."
    ListenTo.Both -> "Each ayah in Arabic, then its translation."
    ListenTo.Translation -> "The translation alone, ayah after ayah."
}
