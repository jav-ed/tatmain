package com.example.quran.feature.welcome

import com.example.quran.core.language.words.WelcomeText
import androidx.compose.runtime.Composable
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pickers.TranslationPicker
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/**
 * The choices below the opening book are the translation (the picker of the settings, so the two never ask
 * differently) and the reciter. The reciter is a row that opens the page of the voices, without the three lines of fine print the settings show under it (the recitation, the audio quality and
 * where it comes from are on that page): someone who has just arrived does not need to be told that a source does not name the recitation. Each choice applies at once, over the same settings
 * as the menu. The parts are laid out by the column of the page.
 */
@Composable
fun WelcomeChoices(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onOpenTranslations: () -> Unit,
    onOpenReciters: () -> Unit,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
) {
    TranslationPicker(translations, settings, onOpenTranslations)
    HairlineDivider()
    MenuRow(WelcomeText.reciter, Reciters.byId(settings.reciterId).name, onOpenReciters, icon = LucideIcons.MicVocal)
    // Off until the reader wants it. It is offered only where a voice reads in the language of the chosen translation, never another language instead.
    val voice = settings.translationVoice.takeIf { it.translationId.substringBefore('.') == settings.translationId?.substringBefore('.') }
    if (voice != null) {
        HairlineDivider()
        SwitchRow(WelcomeText.hearTranslation, settings.listenTo == ListenTo.Both, { on -> onChange { it.copy(listenTo = if (on) ListenTo.Both else ListenTo.Arabic) } },
            description = WelcomeText.hearTranslationLine(voice.languageName))
    }
}
