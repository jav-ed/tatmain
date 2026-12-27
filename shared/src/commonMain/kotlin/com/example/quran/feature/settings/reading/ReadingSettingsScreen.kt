package com.example.quran.feature.settings.reading

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.reading.controls.ReadingControls

/** The settings page for reading: the same controls as the Aa page in the reader, on a page of their own. */
@Composable
fun ReadingSettingsScreen(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit,
    onOpenTranslations: () -> Unit,
) {
    PageScaffold(title = SettingsReadingText.howYouRead, onBack = onBack) {
        ReadingControls(settings, translations, onChange, onOpenReciters, onOpenTranslations = onOpenTranslations)
    }
}
