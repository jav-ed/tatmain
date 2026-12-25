package com.example.quran.core.search.translation

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.TranslationInfo
import com.example.quran.core.model.translation.ExplanationPlace
import com.example.quran.core.translations.mistakes.MistakeHere

/** One source/ayah match. [text] is the original display string, never the matching key. [mistake] is what we know to be wrong there: the words can belong to another ayah. */
class TranslationHit(val ref: AyahRef, val text: String, val source: TranslationInfo, val ranges: List<IntRange>, val mistake: MistakeHere? = null)

/** An ayah whose translation does not hold the words, but one of its explanations does. [text] is that explanation exactly as published, never the words of the ayah. */
class ExplanationHit(val place: ExplanationPlace, val text: String, val source: TranslationInfo, val ranges: List<IntRange>)

/**
 * Count every source/ayah match, but retain only the requested number in Quran order, then stable source-id order. What only the explanations hold is counted and kept apart ([explainedTotal],
 * [explained]), so it can never push out or be taken for a match in a translation.
 */
class TranslationResults(val total: Int, val hits: List<TranslationHit>, val explainedTotal: Int = 0, val explained: List<ExplanationHit> = emptyList())

internal val translationHitOrder: Comparator<TranslationHit> = compareBy({ it.ref.surah }, { it.ref.ayah }, { it.source.id })
internal val explanationHitOrder: Comparator<ExplanationHit> = compareBy({ it.place.ref.surah }, { it.place.ref.ayah }, { it.source.id })
