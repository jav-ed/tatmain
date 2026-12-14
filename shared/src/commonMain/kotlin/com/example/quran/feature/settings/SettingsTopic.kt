package com.example.quran.feature.settings

import com.example.quran.core.design.theme.themes.Look
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.ReaderMark
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.look
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * The topics of the menu, each a row with the current choice written under its title and a page of its own. The order here is the order of the settings page (its groups: what is read,
 * the look, sound and touch) and so also the order of the controls in [ReadingControls], on the page of all the choices and in the Aa page of the reader.
 */
@Serializable
enum class SettingsTopic(val title: String) {
    Translation("Translation"),
    View("Reading layout"),
    Marks("Reading marks"),
    ReadingAids("Reading aids"),
    Theme("Theme"),
    Background("Background"),
    TextSize("Text size"),
    Fonts("Fonts"),
    Reciter("Reciter"),
    Feedback("Touch and feedback");

    /** The current choice of this topic in a few words, for the line under the title in the menu. */
    fun summary(settings: ReadingSettings, translations: List<TranslationChoice>): String = when (this) {
        View -> settings.layout.displayName + " · " + settings.lineSpacing.displayName + " spacing"
        Translation -> translationSummary(settings, translations)
        Reciter -> settings.reciter.name
        // The three faces in the order of the page (Arabic, interface, translation), without their labels, so the line stays on one line.
        Fonts -> "${settings.arabicFont.displayName} · ${settings.interfaceFont.shortName} · ${settings.translationFont.shortName}"
        TextSize -> "Arabic ${settings.arabicSize.roundToInt()} · translation ${settings.translationSize.roundToInt()}"
        // The look by its name, then how the page takes its face: a classic palette is its own face, so it needs no second word.
        Theme -> when {
            settings.followSystem -> "${settings.look.displayName} · follows the phone"
            settings.look == Look.Ink -> "${settings.look.displayName} · ${if (settings.theme.colors.isDark) "always dark" else "always light"}"
            else -> settings.theme.displayName
        }
        Background -> settings.background.displayName
        ReadingAids -> readingAidsSummary(settings)
        Feedback -> "Light vibration ${if (settings.touchFeedback) "on" else "off"} · celebration ${if (settings.celebration) "on" else "off"}"
        Marks -> if (settings.marks.isEmpty()) "None" else ReaderMark.entries.filter { it in settings.marks }.joinToString(", ") { it.displayName }
    }
}

// What the reading aids are set to, in a few words: nothing set is said so, because an empty line would look like a missing value.
private fun readingAidsSummary(settings: ReadingSettings): String {
    val parts = buildList {
        if (settings.keepScreenOn) add("Screen stays on")
        if (settings.autoScroll != AutoScrollSpeed.Off) add("Auto-scroll ${settings.autoScroll.displayName.lowercase()}")
        if (settings.focusMode) add("Focus mode")
    }
    return if (parts.isEmpty()) "None set" else parts.joinToString(" · ")
}

// The chosen translation, and how many more are shown under it (feature R7).
private fun translationSummary(settings: ReadingSettings, translations: List<TranslationChoice>): String {
    val chosen = translations.firstOrNull { it.id == settings.translationId }?.label ?: return "None"
    return if (settings.extraTranslationIds.isEmpty()) chosen else "$chosen and ${settings.extraTranslationIds.size} more"
}
