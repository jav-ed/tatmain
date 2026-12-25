package com.example.quran.feature.settings.reading.controls

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.shownTranslationIds

/** Whether the translators' explanations always stand under their ayah. Offered only while a translation that has some is shown, because it would change nothing otherwise. */
@Composable
internal fun ExplanationControls(settings: ReadingSettings, translations: List<TranslationChoice>, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    if (translations.none { it.explanations > 0 && it.id in settings.shownTranslationIds }) return
    SwitchRow(
        "Always show the explanations", settings.explanationsOpen, { on -> onChange { it.copy(explanationsOpen = on) } },
        description = if (settings.explanationsOpen) "They stand under each ayah, like in a book." else "Tap a small number in the translation to read what the translators explain.",
    )
}
