package com.example.quran.core.search.translation

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.translations.mistakes.MistakeHere
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** One lazily indexed source. Offset maps are allocated for retained hits only, not for every character of every translation. */
internal class TranslationIndex private constructor(private val translation: Translation, private val keys: List<List<String>>, private val explanations: ExplanationIndex?) {
    val id: String get() = translation.info.id
    val characters: Long = (1..SURAH_COUNT).sumOf { surah ->
        val imported = translation.passages.surah(surah).sumOf { it.length.toLong() }
        // Marked sources retain both imported markup and the reader's plain representation.
        val plain = if (translation.plain === translation.passages) 0L else translation.plain.surah(surah).sumOf { it.length.toLong() }
        imported + plain + keys[surah - 1].sumOf { it.length.toLong() }
    } + (explanations?.characters ?: 0L)

    suspend fun search(words: List<String>, limit: Int): TranslationResults = withContext(Dispatchers.Default) {
        var total = 0
        val hits = mutableListOf<TranslationHit>()
        val context = currentCoroutineContext()
        for (surah in 1..SURAH_COUNT) {
            keys[surah - 1].forEachIndexed { index, key ->
                if (index % 32 == 0) context.ensureActive()
                // Avoid one bound contains reference/word iterator per ayah in this full-corpus hot loop.
                var word = 0
                while (word < words.size && key.contains(words[word])) word++
                if (word == words.size) {
                    total++
                    if (hits.size < limit) {
                        val ref = AyahRef(surah, index + 1)
                        val original = translation.plain.ayah(ref)
                        val projection = SearchText.from(original)
                        check(projection.key == key) { "Translation search projection differs from its index: source=$id, ref=$ref" }
                        hits.add(TranslationHit(ref, original, translation.info, projection.ranges(words), translation.mistakes.at(ref)?.let { MistakeHere(id, ref, it) }))
                    }
                }
            }
        }
        context.ensureActive()
        val (explainedTotal, explained) = explanations?.search(words, limit) { ref -> words.all(keys[ref.surah - 1][ref.ayah - 1]::contains) } ?: (0 to emptyList())
        TranslationResults(total, hits, explainedTotal, explained)
    }

    companion object {
        suspend fun create(translation: Translation): TranslationIndex = withContext(Dispatchers.Default) {
            val context = currentCoroutineContext()
            val keys = (1..SURAH_COUNT).map { surah ->
                translation.plain.surah(surah).mapIndexed { index, text ->
                    if (index % 32 == 0) context.ensureActive()
                    translationSearchKey(text)
                }
            }
            context.ensureActive()
            TranslationIndex(translation, keys, ExplanationIndex.create(translation))
        }
    }
}
