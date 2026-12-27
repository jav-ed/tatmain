package com.example.quran.feature.settings.about.contact

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.SettingsAboutContactText

/**
 * Why a person writes to us. The title and the summary are the words of the page, [subjectPart] goes after the app's name in the subject of the draft (English in every language, because we sort by it), [opening] is the first thing the draft says in
 * the reader's own voice and [questions] are the lines the reader fills in (Project_Manag/Docs/Contact/contact_Plan.md). A concern about a picture, a recording or a text has no row of its own that
 * says "yours" or "take down": [Source] is worded for a correction as well as for a request, because a prompt that asks "is this yours?" would suggest we took things without thinking (owner, 2026-10-30).
 */
enum class ContactReason(private val titleWords: () -> String, private val summaryWords: () -> String, val subjectPart: String, private val openingWords: () -> String, private val questionWords: () -> List<String>) {
    Ask(
        { SettingsAboutContactText.ask }, { SettingsAboutContactText.askLine }, "hello", { SettingsAboutContactText.askOpening },
        { listOf(SettingsAboutContactText.askQuestion) },
    ),
    Mistake(
        { SettingsAboutContactText.mistake }, { SettingsAboutContactText.mistakeLine }, "a mistake", { SettingsAboutContactText.mistakeOpening },
        { listOf(SettingsAboutContactText.mistakeQuestion) },
    ),
    Source(
        { SettingsAboutContactText.source }, { SettingsAboutContactText.sourceLine }, "about a source or credit",
        { SettingsAboutContactText.sourceOpening },
        { listOf(SettingsAboutContactText.sourceWhat, SettingsAboutContactText.sourceWish, SettingsAboutContactText.sourceWho) },
    );

    val title: String get() = titleWords()
    val summary: String get() = summaryWords()
    val opening: String get() = openingWords()
    val questions: List<String> get() = questionWords()

    val icon: ImageVector
        get() = when (this) {
            Ask -> LucideIcons.MessageCircle
            Mistake -> LucideIcons.CircleAlert
            // The icon of the Thanks row in Settings, so the two read as the same place.
            Source -> LucideIcons.ScrollText
        }
}
