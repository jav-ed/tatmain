package com.example.quran.core.design.theme.themes

import com.example.quran.core.design.theme.contract.Parts
import com.example.quran.core.language.words.LookStylesText

/** What the reader picks in the theme page: a whole look. Which of its faces is drawn is the light, dark or follow-the-phone switch beside it. */
enum class Look(private val displayNameWords: () -> String, val parts: Parts = Parts()) {
    /** One light face and one night face. */
    Ink({ LookStylesText.ink }),

    /** Today's palettes before Ink: each is one face, so the reader picks one for a light page and one for a dark one. */
    Classic({ LookStylesText.classic });

    val displayName: String get() = displayNameWords()
}
