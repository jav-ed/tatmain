package com.example.quran.feature.settings

import com.example.quran.core.language.words.SettingsTopicsText
import com.example.quran.core.design.theme.themes.Look
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.ReaderMark
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.look
import com.example.quran.core.settings.readingSummary
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * The topics of the menu, each a row with the current choice written under its title and a page of its own. The order here is the order of the settings page (its groups: what is read,
 * the look, sound and touch) and so also the order of the controls in [ReadingControls], on the page of all the choices and in the Aa page of the reader.
 */
@Serializable
enum class SettingsTopic {
    Translation, View, Marks, ReadingAids, Theme, Background, TextSize, Fonts, Reciter, Selector, Feedback;

    val title: String get() = when (this) {
        Translation -> SettingsTopicsText.translation
        View -> SettingsTopicsText.view
        Marks -> SettingsTopicsText.marks
        ReadingAids -> SettingsTopicsText.aids
        Theme -> SettingsTopicsText.theme
        Background -> SettingsTopicsText.background
        TextSize -> SettingsTopicsText.textSize
        Fonts -> SettingsTopicsText.fonts
        Reciter -> SettingsTopicsText.reciter
        Selector -> SettingsTopicsText.selector
        Feedback -> SettingsTopicsText.feedback
    }

    /** The current choice of this topic in a few words, for the line under the title in the menu. */
    fun summary(settings: ReadingSettings, translations: List<TranslationChoice>): String = when (this) {
        View -> SettingsTopicsText.viewLine(settings.layout.displayName, settings.lineSpacing.displayName)
        Translation -> settings.readingSummary(translations)
        Reciter -> settings.reciter.name
        Selector -> settings.quickSelector.run { if (background == style.original) style.title else "${style.title} · ${background.title}" }
        // The three faces in the order of the page (Arabic, interface, translation), without their labels, so the line stays on one line.
        Fonts -> "${settings.arabicFont.displayName} · ${settings.interfaceFont.shortName} · ${settings.translationFont.shortName}"
        TextSize -> SettingsTopicsText.textSizeLine(settings.arabicSize.roundToInt(), settings.translationSize.roundToInt())
        // The look by its name, then how the page takes its face: a classic palette is its own face, so it needs no second word.
        Theme -> when {
            settings.followSystem -> SettingsTopicsText.themeFollows(settings.look.displayName)
            settings.look == Look.Ink -> if (settings.theme.colors.isDark) SettingsTopicsText.themeDark(settings.look.displayName) else SettingsTopicsText.themeLight(settings.look.displayName)
            else -> settings.theme.displayName
        }
        Background -> settings.background.displayName
        ReadingAids -> readingAidsSummary(settings)
        Feedback -> when {
            settings.touchFeedback && settings.celebration -> SettingsTopicsText.feedbackBoth
            settings.touchFeedback -> SettingsTopicsText.feedbackTouch
            settings.celebration -> SettingsTopicsText.feedbackCelebration
            else -> SettingsTopicsText.feedbackNone
        }
        Marks -> if (settings.marks.isEmpty()) SettingsTopicsText.noMarks else ReaderMark.entries.filter { it in settings.marks }.joinToString(", ") { it.displayName }
    }
}

// What the reading aids are set to, in a few words: nothing set is said so, because an empty line would look like a missing value.
private fun readingAidsSummary(settings: ReadingSettings): String {
    val parts = buildList {
        if (settings.keepScreenOn) add(SettingsTopicsText.aidScreen)
        if (settings.autoScroll != AutoScrollSpeed.Off) add(SettingsTopicsText.aidScroll(settings.autoScroll.displayName.lowercase()))
        if (settings.focusMode) add(SettingsTopicsText.aidFocus)
    }
    return if (parts.isEmpty()) SettingsTopicsText.noAids else parts.joinToString(" · ")
}
