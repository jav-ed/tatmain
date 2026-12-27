package com.example.quran.feature.settings.reading

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.selection.NavigationTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.SettingRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.levelArrival
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.feature.settings.reading.controls.TopicControls
import com.example.quran.feature.settings.reading.controls.typography.ArabicStyleList
import com.example.quran.feature.settings.reading.controls.typography.LatinFontRows

private enum class ReadingTab { Text, Layout, Theme, Translations }

private enum class FontUse(private val titleWords: () -> String) {
    Arabic({ SettingsReadingText.arabicStyle }), Interface({ SettingsReadingText.appFont }), Translation({ SettingsReadingText.translationFont });

    val title: String get() = titleWords()
}

/** Aa opens a page over the reader or a dua. Only the current choice scrolls, so the tabs stay within reach. */
@Composable
fun ReadingAppearanceScreen(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    sample: TextSample?,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTranslations: () -> Unit,
    onBack: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(ReadingTab.Text) }
    var font by rememberSaveable { mutableStateOf<FontUse?>(null) }
    val choosing = font
    val returnToText = { font = null }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = choosing != null, onBackCompleted = returnToText)
    // Keep the text controls at the same position while the typeface list owns its own scroll.
    val textScroll = rememberScrollState()
    val arrival = Modifier.levelArrival(inDetail = choosing != null)
    key(choosing) {
        PageScaffold(
            panelKey = tab,
            panelScroll = textScroll.takeIf { choosing == null && tab == ReadingTab.Text },
            panelModifier = arrival,
            title = choosing?.title ?: SettingsReadingText.howYouRead,
            onBack = if (choosing == null) onBack else returnToText,
            actions = {
                if (choosing == null) IconSymbolButton(LucideIcons.Settings, SettingsReadingText.allSettings, onOpenSettings)
            },
            pinned = {
                if (choosing == null) {
                    NavigationTabs(ReadingTab.entries.map { it.name }, tab.ordinal, { tab = ReadingTab.entries[it] }, Modifier.padding(horizontal = Spacing.pageSide))
                }
            },
        ) {
            if (choosing != null) {
                when (choosing) {
                    FontUse.Arabic -> ArabicStyleList(settings.arabicFont, showHeading = false) { face -> onChange { it.copy(arabicFont = face) } }
                    FontUse.Interface, FontUse.Translation -> LatinFontRows(settings, choosing == FontUse.Translation, onChange, sample)
                }
                return@PageScaffold
            }
            when (tab) {
                ReadingTab.Text -> {
                    TopicControls(SettingsTopic.TextSize, settings, translations, onChange, sizeSample = sample)
                    Column {
                        HairlineDivider()
                        FontUse.entries.forEach { use ->
                            val current = when (use) {
                                FontUse.Arabic -> settings.arabicFont.displayName
                                FontUse.Interface -> settings.interfaceFont.shortName
                                FontUse.Translation -> settings.translationFont.shortName
                            }
                            SettingRow(use.title, { font = use }, value = current)
                            HairlineDivider()
                        }
                    }
                }
                ReadingTab.Layout -> {
                    TopicControls(SettingsTopic.View, settings, translations, onChange, alone = true)
                    // Keep the choices still when the arrangement changes the height of the preview.
                    if (sample != null) TextPreview(sample, settings, settings.layout)
                }
                ReadingTab.Theme -> {
                    TopicControls(SettingsTopic.Theme, settings, translations, onChange, alone = true)
                    TopicControls(SettingsTopic.Background, settings, translations, onChange)
                }
                ReadingTab.Translations -> TopicControls(SettingsTopic.Translation, settings, translations, onChange, onOpenTranslations = onOpenTranslations)
            }
        }
    }
}
