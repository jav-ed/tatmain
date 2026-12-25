package com.example.quran.feature.reader.ayah.translation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.example.quran.core.translations.mistakes.MistakeHere
import com.example.quran.core.app.AppState
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.model.translation.FoundText
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.shownTranslationIds

/**
 * The line for a search result whose translation the reader does not have on the page (owner, 2026-12-23): it stands under that one ayah, with its name, and what the reader chose stays as it is.
 * Null when there is nothing to add, because the translation is shown anyway.
 */
@Composable
internal fun foundTranslation(state: AppState.Ready, found: FoundText?, layout: ReaderLayout, size: Float, load: suspend (id: String) -> Translation): TranslationLine? {
    val settings = state.settings
    if (found == null || (layout.showsTranslation && found.translationId in settings.shownTranslationIds)) return null
    // The page can lie under others while its translation is removed from the phone in Downloads. Then nothing is left to show.
    val choice = state.translationChoices.firstOrNull { it.id == found.translationId } ?: return null
    val translation by produceState<Translation?>(null, found.translationId) { value = load(found.translationId) }
    val slot = translation?.let { TranslationSlot.Text(it.passages.ayah(found.ref), it.explanations?.of(found.ref).orEmpty(), it.mistakes.at(found.ref)?.let { mistake -> MistakeHere(choice.id, found.ref, mistake) }) } ?: TranslationSlot.Loading
    return TranslationLine(slot, choice.label, translationStyle(translationFace(choice.id, settings.translationFont), size, settings.lineSpacing), settings.explanationsOpen, found.explanation)
}
