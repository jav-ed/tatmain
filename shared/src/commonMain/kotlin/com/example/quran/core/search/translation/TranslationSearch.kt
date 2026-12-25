package com.example.quran.core.search.translation

import com.example.quran.core.model.translation.Translation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Native search of installed sources. Sequential loading and a bounded cache keep the entire catalogue out of RAM. */
class TranslationSearch(
    private val load: suspend (String) -> Translation,
    private val maxCachedCharacters: Long = DEFAULT_MAX_CACHED_CHARACTERS,
) {
    private val mutex = Mutex()
    private val cached = linkedMapOf<String, TranslationIndex>()
    private var cachedCharacters = 0L

    init {
        require(maxCachedCharacters >= 0) { "Translation search cache budget must be nonnegative, got $maxCachedCharacters" }
    }

    suspend fun search(ids: List<String>, query: String, limit: Int): TranslationResults {
        require(limit > 0) { "Translation search result limit must be positive, got $limit" }
        require(ids.isNotEmpty() && ids.none { it.isBlank() } && ids.distinct().size == ids.size) {
            "Translation search needs distinct, nonblank installed source IDs"
        }
        val words = translationSearchWords(query)
        require(words.isNotEmpty()) { "Translation search query has no searchable words" }
        return mutex.withLock {
            // A catalogue-wide scan must not evict its warm sources before reaching them, then repeat that cycle forever.
            val protected = cached.keys.intersect(ids.toSet())
            val hits = mutableListOf<TranslationHit>()
            var total = 0
            val explained = mutableListOf<ExplanationHit>()
            var explainedTotal = 0
            for (id in ids.sorted()) {
                currentCoroutineContext().ensureActive()
                val index = removeCached(id) ?: TranslationIndex.create(load(id)).also {
                    check(it.id == id) { "Translation search loader returned source=${it.id} for requested source=$id" }
                }
                retain(index, protected)
                val found = index.search(words, limit)
                total += found.total
                hits.addAll(found.hits)
                hits.sortWith(translationHitOrder)
                while (hits.size > limit) hits.removeAt(hits.lastIndex)
                explainedTotal += found.explainedTotal
                explained.addAll(found.explained)
                explained.sortWith(explanationHitOrder)
                while (explained.size > limit) explained.removeAt(explained.lastIndex)
            }
            currentCoroutineContext().ensureActive()
            TranslationResults(total, hits, explainedTotal, explained)
        }
    }

    /** The sources whose index is kept now. */
    suspend fun held(): Set<String> = mutex.withLock { cached.keys.toSet() }

    /** Removing a pack invalidates both its imported text and its disposable search index. */
    suspend fun keepOnly(ids: Set<String>) = mutex.withLock {
        val removed = cached.keys.filter { it !in ids }
        removed.forEach(::removeCached)
        removed.isNotEmpty()
    }

    private fun removeCached(id: String): TranslationIndex? = cached.remove(id)?.also { cachedCharacters -= it.characters }

    private fun retain(index: TranslationIndex, protected: Set<String>) {
        // Oversized sources are still searched, one at a time; the budget controls retention, never search coverage.
        if (index.characters > maxCachedCharacters) return
        while (cachedCharacters + index.characters > maxCachedCharacters) {
            val victim = cached.keys.firstOrNull { it !in protected } ?: return
            removeCached(victim)
        }
        cached[index.id] = index
        cachedCharacters += index.characters
    }

    companion object {
        // Must fit all bundled sources with their markup, or every search loads one of them again. Five need about 10,250,000 with the explanations of Rowwad; at most 22 MB of UTF-16 payload plus object overhead.
        const val DEFAULT_MAX_CACHED_CHARACTERS: Long = 11_000_000
    }
}
