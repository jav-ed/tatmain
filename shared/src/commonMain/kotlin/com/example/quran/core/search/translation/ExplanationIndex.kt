package com.example.quran.core.search.translation

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.ExplanationPlace
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.translation.Translation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** The explanations of one translation, ready to be searched. Only the ayat that have some are held, in the order of the Quran. */
internal class ExplanationIndex private constructor(private val translation: Translation, private val explained: List<Explained>) {
    private class Explained(val ref: AyahRef, val texts: List<String>, val keys: List<String>)

    val characters: Long = explained.sumOf { ayah -> ayah.texts.sumOf { it.length.toLong() } + ayah.keys.sumOf { it.length.toLong() } }

    /** The ayat with an explanation that holds all [words], leaving out those whose own words do ([inText]): they are found already. An ayah counts once, with its first such explanation. */
    suspend fun search(words: List<String>, limit: Int, inText: (AyahRef) -> Boolean): Pair<Int, List<ExplanationHit>> {
        var total = 0
        val hits = mutableListOf<ExplanationHit>()
        val context = currentCoroutineContext()
        explained.forEachIndexed { index, ayah ->
            if (index % 32 == 0) context.ensureActive()
            val at = ayah.keys.indexOfFirst { key -> words.all(key::contains) }
            if (at < 0 || inText(ayah.ref)) return@forEachIndexed
            total++
            if (hits.size >= limit) return@forEachIndexed
            val projection = SearchText.from(ayah.texts[at])
            check(projection.key == ayah.keys[at]) { "Explanation search projection differs from its index: source=${translation.info.id}, ref=${ayah.ref}, explanation=${at + 1}" }
            hits += ExplanationHit(ExplanationPlace(ayah.ref, translation.info.id, at + 1), ayah.texts[at], translation.info, projection.ranges(words))
        }
        return total to hits
    }

    companion object {
        /** Null for a translation without explanations. */
        suspend fun create(translation: Translation): ExplanationIndex? {
            val explanations = translation.explanations ?: return null
            val context = currentCoroutineContext()
            val explained = (1..SURAH_COUNT).flatMap { surah ->
                context.ensureActive()
                explanations.surah(surah).mapIndexedNotNull { index, texts -> if (texts.isEmpty()) null else Explained(AyahRef(surah, index + 1), texts, texts.map(::translationSearchKey)) }
            }
            return ExplanationIndex(translation, explained)
        }
    }
}
