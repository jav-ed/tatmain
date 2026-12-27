package com.example.quran.core.settings

import com.example.quran.core.language.words.TranslationsChooseText
import com.example.quran.core.model.translation.TranslationChoice

// The catalogue stores reading aids alongside translations. Both use the same verified files and display slots.
internal fun String.isTransliteration() = endsWith(".transliteration")

internal val ReadingSettings.primaryTranslation: String?
    get() = shownTranslationIds.firstOrNull { !it.isTransliteration() }

internal fun ReadingSettings.readingSummary(choices: List<TranslationChoice>): String {
    val ids = shownTranslationIds
    if (ids.isEmpty()) return TranslationsChooseText.arabicOnly
    val primary = primaryTranslation
    val labels = choices.associateBy { it.id }
    val parts = mutableListOf<String>()
    if (primary != null) {
        parts += labels.getValue(primary).label
        val more = ids.count { !it.isTransliteration() } - 1
        if (more > 0) parts += TranslationsChooseText.more(more)
    }
    for (id in ids.filter { it.isTransliteration() }) {
        parts += TranslationsChooseText.transliterationOf(labels.getValue(id).languageName)
    }
    return parts.joinToString(" · ")
}

/** Preserve aids even when a previous version put one first. Arabic only clears every line. */
internal fun ReadingSettings.withReadingSource(id: String?): ReadingSettings {
    if (id == null) return withShownTranslations(emptyList()).copy(layout = ReaderLayout.ArabicOnly)
    // An explicit choice must be visible even when the previous layout hid every translation.
    val visible = if (layout == ReaderLayout.ArabicOnly) copy(layout = ReaderLayout.Stacked) else this
    val shown = shownTranslationIds
    if (id.isTransliteration()) {
        if (id in shown) return visible
        check(shown.size < MAX_SHOWN_TRANSLATIONS) { "No room to add reading aid $id alongside $shown" }
        return visible.withShownTranslations(shown + id)
    }
    val previous = primaryTranslation
    if (id == previous) return visible
    return visible.withShownTranslations(listOf(id) + shown.filter { it != previous && it != id })
}

internal fun ReadingSettings.toggleReadingAid(id: String): ReadingSettings {
    require(id.isTransliteration()) { "Expected a transliteration ID, got $id" }
    if (id !in shownTranslationIds) return withReadingSource(id)
    return if (shownTranslationIds.size == 1) withReadingSource(null) else withTranslationRemoved(id)
}
