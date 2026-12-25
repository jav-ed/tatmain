package com.example.quran.feature.reader.actions

import com.example.quran.core.translations.mistakes.noticesFor
import com.example.quran.core.app.AppState
import com.example.quran.core.model.text.ArabicScript
import com.example.quran.core.model.Quran
import com.example.quran.core.model.SavedPassage

/**
 * Plain text can reach an app without AlQuran Neo. Always pair the unchanged Tanzil passages with their own credit.
 * An image card embeds the selected typeface and keeps the reader's edition.
 * One ayah and a run use the same text, see [passageCopyText].
 */
fun passageText(state: AppState.Ready, quran: Quran, passage: SavedPassage): String {
    val surah = quran.metadata.surah(passage.surah)
    val indexes = (passage.first.ayah - 1) until passage.last.ayah
    val arabic = quran.arabic.surah(passage.surah).slice(indexes)
    val translation = state.translation?.plain?.surah(passage.surah)?.slice(indexes)
    return passageCopyText(surah, passage.first.ayah, arabic, ArabicScript.Madani.source, translation, translation?.let { state.translation.info.credit }, state.translation?.mistakes?.noticesFor(passage).orEmpty())
}
