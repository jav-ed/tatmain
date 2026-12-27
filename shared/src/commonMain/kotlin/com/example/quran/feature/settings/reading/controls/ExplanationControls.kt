package com.example.quran.feature.settings.reading.controls

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.shownTranslationIds

/** Whether the translators' explanations always stand under their ayah. Offered only while a translation that has some is shown, because it would change nothing otherwise. */
@Composable
internal fun ExplanationControls(settings: ReadingSettings, translations: List<TranslationChoice>, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    if (translations.none { it.explanations > 0 && it.id in settings.shownTranslationIds }) return
    SwitchRow(
        SettingsReadingText.alwaysExplain, settings.explanationsOpen, { on -> onChange { it.copy(explanationsOpen = on) } },
        description = if (settings.explanationsOpen) SettingsReadingText.alwaysExplainLine else SettingsReadingText.tapNumber,
    )
}
