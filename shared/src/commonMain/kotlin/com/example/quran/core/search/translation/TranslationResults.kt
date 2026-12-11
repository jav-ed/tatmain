package com.example.quran.core.search.translation

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.TranslationInfo

/** One source/ayah match. [text] is the original display string, never the matching key. */
class TranslationHit(val ref: AyahRef, val text: String, val source: TranslationInfo, val ranges: List<IntRange>)

/** Count every source/ayah match, but retain only the requested number in Quran order, then stable source-id order. */
class TranslationResults(val total: Int, val hits: List<TranslationHit>)

internal val translationHitOrder: Comparator<TranslationHit> = compareBy({ it.ref.surah }, { it.ref.ayah }, { it.source.id })
