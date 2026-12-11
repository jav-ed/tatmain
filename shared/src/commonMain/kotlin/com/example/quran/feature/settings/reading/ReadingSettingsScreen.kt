package com.example.quran.feature.settings.reading

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.reading.controls.ReadingControls

/** The settings page for reading: the same controls as the quick sheet in the reader, on a page of their own. */
@Composable
fun ReadingSettingsScreen(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit,
    onGetMoreTranslations: (() -> Unit)? = null,
) {
    PageScaffold(title = "How you read", onBack = onBack) {
        ReadingControls(settings, translations, onChange, onOpenReciters, onGetMoreTranslations = onGetMoreTranslations)
    }
}
