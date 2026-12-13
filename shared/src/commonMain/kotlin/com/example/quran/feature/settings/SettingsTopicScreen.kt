package com.example.quran.feature.settings

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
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
    /** The preview uses only the installed text. */
    sample: TextSample?,
    onBack: () -> Unit,
    onOpenReciters: () -> Unit,
    onGetMoreTranslations: (() -> Unit)? = null,
) {
    PageScaffold(title = topic.title, onBack = onBack) {
        if (topic == SettingsTopic.TextSize && sample != null) TextPreview(sample, settings)
        TopicControls(topic, settings, translations, onChange, onOpenReciters, onGetMoreTranslations, alone = true)
        if (topic == SettingsTopic.View && sample != null) TextPreview(sample, settings, settings.layout)
    }
}
