package com.example.quran.feature.welcome

import androidx.compose.runtime.Composable
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pickers.TranslationPicker
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.withChosenTranslation

/**
 * What the reader can do on the first-run page, on the paper under the card: the sentence that says there are two choices, the translation (the picker of the settings, so the two never ask
 * differently) and the reciter. The reciter is a row that opens the page of the voices, without the three lines of fine print the settings show under it (the recitation, the audio quality and
 * where it comes from are on that page): someone who has just arrived does not need to be told that a source does not name the recitation. Each choice applies at once, over the same settings
 * as the menu. The parts are laid out by the column of the page.
 */
@Composable
fun WelcomeChoices(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    onOpenReciters: () -> Unit,
) {
    NoWidowText("Two choices to start with, and you can change both later in the menu. Or skip them and start reading at once.", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
    TranslationPicker(translations, settings.translationId) { id -> onChange { it.withChosenTranslation(id) } }
    HairlineDivider()
    MenuRow("Reciter", Reciters.byId(settings.reciterId).name, onOpenReciters, icon = LucideIcons.MicVocal)
}
