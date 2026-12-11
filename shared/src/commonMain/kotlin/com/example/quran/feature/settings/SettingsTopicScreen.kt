package com.example.quran.feature.settings

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.shownTranslationIds
import com.example.quran.feature.settings.reading.TextPreview
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.feature.settings.reading.controls.TopicControls

/** One topic of the menu on a page of its own: its controls, over the same state as everywhere else. */
@Composable
fun SettingsTopicScreen(
    topic: SettingsTopic,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    /** The words of the preview on the text size page, or null while the Quran text is on its way: the page then has no preview. */
    sample: TextSample?,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit,
    onGetMoreTranslations: (() -> Unit)? = null,
) {
    PageScaffold(title = topic.title, onBack = onBack) {
        // The size shows itself in a preview on top, set in the face and size the translation is read in. The fonts need none: every choice of that page is already set in its own font.
        if (topic == SettingsTopic.TextSize && sample != null) {
            TextPreview(sample, translationStyle(translationFace(settings.shownTranslationIds.firstOrNull(), settings.translationFont), settings.translationSize, settings.lineSpacing))
        }
        TopicControls(topic, settings, translations, onChange, onOpenReciters, onGetMoreTranslations, alone = true)
    }
}
