package com.example.quran.feature.reader.actions

import com.example.quran.core.app.AppState
import com.example.quran.core.model.Quran
import com.example.quran.core.model.SavedPassage

/**
 * The text copied or shared for a saved place: the Arabic of its ayat as imported, in the script the reader reads (or the one that can be read in any font, ArabicScript.apart), the translation when it is loaded, the place and the credit.
 * One ayah and a run use the same text, see [passageCopyText].
 */
fun passageText(state: AppState.Ready, quran: Quran, passage: SavedPassage): String {
    val surah = quran.metadata.surah(passage.surah)
    val indexes = (passage.first.ayah - 1) until passage.last.ayah
    val script = state.settings.arabicFont.script.apart
    val arabic = quran.arabicIn(script).surah(passage.surah).slice(indexes)
    val translation = state.translation?.plain?.surah(passage.surah)?.slice(indexes)
    return passageCopyText(surah, passage.first.ayah, arabic, script.source, translation, translation?.let { state.translation.info.name })
}
