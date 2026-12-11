package com.example.quran.feature.settings.about.contact

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.icons.LucideIcons

/**
 * Why a person writes to us. The title and the summary are the words of the page, [subjectPart] goes after the app's name in the subject of the draft, [opening] is the first thing the draft says in
 * the reader's own voice and [questions] are the lines the reader fills in (Project_Manag/Docs/Contact/contact_Plan.md). A concern about a picture, a recording or a text has no row of its own that
 * says "yours" or "take down": [Source] is worded for a correction as well as for a request, because a prompt that asks "is this yours?" would suggest we took things without thinking (owner, 2026-10-30).
 */
enum class ContactReason(val title: String, val summary: String, val subjectPart: String, val opening: String, val questions: List<String>) {
    Ask(
        "Ask or tell us something", "A question, an idea or a thank you", "hello", "I would like to tell you something.",
        listOf("My message:"),
    ),
    Mistake(
        "Tell us about a mistake", "Something wrong or missing: a word, a credit, a button", "a mistake", "I found something wrong.",
        listOf("What is wrong, and where (please tell us):"),
    ),
    Source(
        "About a source or credit", "To correct a credit, or to ask us to take something out", "about a source or credit",
        "I am writing about something in the app: a picture, a recording, a text or a credit.",
        listOf("What it is and where I saw it:", "What I would like (a correction, or to have it taken out):", "Who I am and how this is connected to me:"),
    );

    val icon: ImageVector
        get() = when (this) {
            Ask -> LucideIcons.MessageCircle
            Mistake -> LucideIcons.CircleAlert
            // The icon of the Sources and credits row in Settings, so the two read as the same place.
            Source -> LucideIcons.ScrollText
        }
}
