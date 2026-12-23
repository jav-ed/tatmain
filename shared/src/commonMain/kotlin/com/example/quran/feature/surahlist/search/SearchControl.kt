package com.example.quran.feature.surahlist.search

import com.example.quran.core.search.translation.TranslationHit
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.feature.surahlist.search.match.SearchSource
import com.example.quran.core.search.translation.ExplanationHit

/**
 * What the search of the All surahs page needs from the app: the translations it can read ([source]) and the way to search them, what was searched lately with the ways to remember and to forget it,
 * and what opening a found translation does (the app makes that translation the one to read with and opens the reader there).
 */
class SearchControl(
    val source: SearchSource,
    val translations: suspend (List<String>, String, Int) -> TranslationResults,
    val onOpenTranslation: (TranslationHit) -> Unit,
    /** Opens the reader at the ayah with that explanation already open. */
    val onOpenExplanation: (ExplanationHit) -> Unit,
    val recent: List<String>,
    val onSearched: (String) -> Unit,
    val onClearRecent: () -> Unit,
)
