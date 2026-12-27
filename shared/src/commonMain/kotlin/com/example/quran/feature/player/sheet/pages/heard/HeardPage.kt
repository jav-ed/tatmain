package com.example.quran.feature.player.sheet.pages.heard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.LanguageMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.contact.report.SOMETHING_WRONG
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.language.words.PlayerHeardText
import com.example.quran.core.language.words.SettingsChoicesText

/** What the listener chose to hear (feature A14) and how it is changed. The player is given none where the platform cannot play a translation. */
class HeardChoice(
    val listenTo: ListenTo, val voice: TranslationVoice, val used: List<String>,
    /** Whether a reading is heard over the internet too, or only once it is on the phone. */
    val streams: Boolean,
    /** Opens the page where the reading is kept on the phone, or null where nothing can be downloaded. */
    val onKeep: ((TranslationVoice) -> Unit)?,
    val onChange: (ListenTo, TranslationVoice) -> Unit,
) {
    val translated: Boolean get() = listenTo != ListenTo.Arabic

    /** Choosing a language turns the translation on, because nobody picks a language not to hear it. */
    fun hear(other: TranslationVoice) = onChange(if (translated) listenTo else ListenTo.Both, other)
}

/** The name of the page where it is chosen, and of the row that opens it. */
val WHAT_YOU_HEAR: String get() = PlayerHeardText.title

/** What a listener who hears only the recitation is invited to, on the face of the player and on the page. */
private val INVITATION: String get() = PlayerHeardText.hearTranslation

/** The choice in a few words, for the line under the reciter and the row in Options. [ListenTo.Arabic] names what can be had, so the way to another language is found. */
internal fun HeardChoice.inWords(): String = when (listenTo) {
    ListenTo.Arabic -> INVITATION
    ListenTo.Both -> PlayerHeardText.both(voice.languageName)
    ListenTo.Translation -> PlayerHeardText.only(voice.languageName)
}

/**
 * Who is heard: the reciter and under him the reader of the translation, in the order they are heard, each on or off, and the languages at hand ([LanguagesAtHand]). The ring is round the one who speaks now, which shows "one after the
 * other" without a sentence. A choice is heard at once, from the ayah that plays, so no sample is needed. At least one is always on: turning off the last one turns on the other.
 */
@Composable
internal fun HeardPage(state: PlayerState.Playing, choice: HeardChoice, reciterMark: @Composable (Reciter, Dp) -> Unit, onLanguages: () -> Unit, onReport: () -> Unit) {
    val voice = choice.voice
    val recited = choice.listenTo != ListenTo.Translation
    val translated = choice.translated
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column {
            VoiceRow(state.reciter.name, SettingsChoicesText.arabic, recited, speaks = recited && !state.translating, quiet = !recited, { choice.onChange(if (recited) ListenTo.Translation else ListenTo.Both, voice) }) { side ->
                reciterMark(state.reciter, side)
            }
            ThenArrow(shown = recited && translated)
            // A surah that cannot be read in turns is only recited. The switch stays on, because the choice holds for the next one, and the note says why.
            val silent = translated && state.turns.none { it.translation }
            val change = { choice.onChange(if (!translated) ListenTo.Both else ListenTo.Arabic, voice) }
            if (translated) VoiceRow(voice.title, voice.detail, true, speaks = state.translating, quiet = silent, change) { side -> LanguageMark(voice.sign, side) }
            else VoiceRow(INVITATION, "${voice.ownName} · ${voice.title}", false, speaks = false, quiet = false, change) { side -> EmptyPlace(voice.sign, side) }
        }
        state.said?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
        LanguagesAtHand(choice, onLanguages)
        val keep = choice.onKeep
        if (translated && keep != null) TextButton(if (choice.streams) PlayerHeardText.downloadOffline(voice.languageName) else PlayerHeardText.download(voice.languageName), { keep(voice) }, atStart = true)
        TextButton(SOMETHING_WRONG, onReport, atStart = true)
    }
}
