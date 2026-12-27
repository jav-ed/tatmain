package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.isWideScreen
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pickers.ReciterPicker
import com.example.quran.core.design.components.pickers.TranslationPicker
import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.feature.settings.reading.MoreTranslations
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.feature.settings.reading.controls.theme.ThemeControls
import com.example.quran.feature.settings.reading.controls.typography.FontControls
import com.example.quran.feature.settings.reading.controls.typography.LineSpacingPicker
import com.example.quran.feature.settings.reading.controls.typography.TextSizeControls

/**
 * Every reading choice, as one group of controls: view, translation, reciter, fonts, sizes and theme. The Aa
 * page in the reader and the settings page both show exactly this, over the same state, so the two can never
 * disagree. A change applies at once. Each [SettingsTopic] is also shown alone by [TopicControls], on its own page of the menu.
 */
@Composable
fun ReadingControls(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    /** Opens the page of the reciters, where a voice is chosen. */
    onOpenReciters: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTranslations: () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        SettingsTopic.entries.forEach { TopicControls(it, settings, translations, onChange, onOpenReciters, onOpenTranslations) }
    }
}

/**
 * The controls of one topic of the menu, the same ones that [ReadingControls] shows among the others. On a page of its own ([alone]) a label that would only repeat the title of the page
 * (View, Background, Theme) is left out, as a name is said once.
 */
@Composable
fun TopicControls(
    topic: SettingsTopic,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    /** Opens the page of the reciters, where a voice is chosen. Null where the topic is not the reciter's, such as the tabs of the Aa page, which hold no reciter. */
    onOpenReciters: (() -> Unit)? = null,
    /** Only the translation topic needs the language sheet. */
    onOpenTranslations: (() -> Unit)? = null,
    alone: Boolean = false,
    sizeSample: TextSample? = null,
) {
    val typography = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        when (topic) {
            SettingsTopic.View -> {
                val wide = isWideScreen()
                // Side by side is offered where there is room for it. A saved choice of it stays shown, so the control tells the truth.
                val layouts = ReaderLayout.entries.filter { it != ReaderLayout.SideBySide || wide || settings.layout == it }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    if (!alone) QuranText(SettingsReadingText.view, typography.label, color = QuranTheme.colors.ornamentText)
                    LayoutPicker(settings.layout, layouts, { layout -> onChange { it.copy(layout = layout) } })
                }
                SpacingSection(settings, onChange)
                if (settings.layout == ReaderLayout.SideBySide && !wide) {
                    QuranText(SettingsReadingText.needsWider, typography.caption, color = QuranTheme.colors.textSecondary)
                }
            }
            SettingsTopic.Translation -> {
                TranslationPicker(translations, settings, checkNotNull(onOpenTranslations) { "The Translation topic needs a language sheet" })
                ExplanationControls(settings, translations, onChange)
                MoreTranslations(settings, translations, onChange)
            }
            SettingsTopic.Reciter -> ReciterPicker(settings.reciterId, checkNotNull(onOpenReciters) { "The reciter row needs the way to the reciters, none was given" })
            SettingsTopic.Fonts -> FontControls(settings, onChange)
            SettingsTopic.TextSize -> {
                TextSizeControls(settings, onChange, translations, sizeSample)
                if (alone) SpacingSection(settings, onChange)
            }
            SettingsTopic.Theme -> ThemeControls(settings, onChange, alone)
            SettingsTopic.Background -> BackgroundControls(settings, onChange, alone)
            SettingsTopic.Marks -> MarkControls(settings, onChange)
            SettingsTopic.ReadingAids -> AidControls(settings, onChange)
            SettingsTopic.Selector -> SelectorControls(settings.quickSelector, alone) { edit -> onChange { it.copy(quickSelector = edit(it.quickSelector)) } }
            SettingsTopic.Feedback -> FeedbackControls(settings, onChange)
        }
    }
}

@Composable
private fun BackgroundControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, alone: Boolean) {
    val typography = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        // Each background is shown as the reader draws it, so the choice is made by looking.
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (!alone) QuranText(DownloadsKindsText.background, typography.label, color = QuranTheme.colors.ornamentText)
            BackgroundPicker(settings.background, { background -> onChange { it.copy(background = background) } })
            QuranText(SettingsReadingText.veil, typography.caption, color = QuranTheme.colors.textSecondary)
        }
        // Only a background that moves has a movement to choose. Still is the reduce-motion choice (Q13).
        if (settings.background.moves) {
            if (LocalSystemReducesMotion.current) {
                QuranText(SettingsReadingText.lessMotion, typography.caption, color = QuranTheme.colors.textSecondary)
            }
            TabsSection(SettingsReadingText.movement, listOf(SettingsReadingText.moving, SettingsReadingText.still), if (settings.animateBackground) 0 else 1, onSelect = { index -> onChange { it.copy(animateBackground = index == 0) } })
            if (settings.background.moves && settings.animateBackground) {
                QuranText(SettingsReadingText.movesWhilePlaying, typography.caption, color = QuranTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun SpacingSection(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(SettingsReadingText.lineSpacing, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        LineSpacingPicker(settings.lineSpacing) { spacing -> onChange { it.copy(lineSpacing = spacing) } }
    }
}
