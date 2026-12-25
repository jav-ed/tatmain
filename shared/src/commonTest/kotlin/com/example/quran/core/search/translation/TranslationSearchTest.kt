package com.example.quran.core.search.translation

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.ExplanationPlace
import com.example.quran.core.model.translation.Explanations
import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Synthetic sources only. Guards source attribution, bounded results, cache lifecycle and cancelled requests. */
class TranslationSearchTest {
    private fun fixture(id: String, lines: List<String>) = Translation(
        TranslationInfo(id, "Synthetic $id", "Fixture writer", "English", "fixture", "fixture:$id"),
        Passages(List(114) { if (it == 0) lines else listOf("padding") }),
    )

    @Test
    fun allSourcesAreMergedInQuranOrderWithSourceIdsBreakingTies() = runTest {
        val sources = mapOf("a" to fixture("a", listOf("nothing", "Café alpha")), "b" to fixture("b", listOf("alpha", "alpha")))
        val engine = TranslationSearch(load = sources::getValue)
        val result = engine.search(listOf("b", "a"), "alpha", 2)
        assertEquals(3, result.total)
        assertEquals(listOf(AyahRef(1, 1), AyahRef(1, 2)), result.hits.map { it.ref })
        assertEquals(listOf("b", "a"), result.hits.map { it.source.id })
        val all = engine.search(listOf("a", "b"), "alpha", 10)
        assertEquals(listOf("b", "a", "b"), all.hits.map { it.source.id })
        assertEquals("Café alpha", all.hits[1].text)
    }

    // An explanation must never look like the words of the ayah, nor take the place of a match in the translation.
    @Test
    fun wordsOnlyInAnExplanationAreFoundApartAndAnAyahFoundByItsTextIsNotRepeated() = runTest {
        val plain = fixture("a", listOf("alpha[1]", "beta[1] gamma[2]"))
        val notes = Explanations(List(114) { if (it == 0) listOf(listOf("more on alpha"), listOf("about delta", "alpha, again")) else listOf(emptyList()) })
        val engine = TranslationSearch(load = { Translation(plain.info, plain.passages, notes) })
        val result = engine.search(listOf("a"), "Alpha", 5)
        assertEquals(listOf(AyahRef(1, 1)), result.hits.map { it.ref })
        assertEquals(1, result.explainedTotal)
        val found = result.explained.single()
        assertEquals(ExplanationPlace(AyahRef(1, 2), "a", 2), found.place)
        assertEquals("alpha, again", found.text)
        assertEquals(listOf(0..4), found.ranges)
        // Words spread over a text and its explanation, or over two explanations, are no match.
        assertEquals(0, engine.search(listOf("a"), "beta delta", 5).run { total + explainedTotal })
        assertEquals(0, engine.search(listOf("a"), "delta alpha", 5).run { total + explainedTotal })
    }

    @Test
    fun accentQueryUsesOriginalTextAndRanges() = runTest {
        val engine = TranslationSearch(load = { fixture(it, listOf("😀 Cafe\u0301")) })
        val hit = engine.search(listOf("source"), "cafe", 1).hits.single()
        assertEquals("😀 Cafe\u0301", hit.text)
        assertEquals(listOf(3..7), hit.ranges)
    }

    @Test
    fun removedSourceIsRebuiltAndOversizedSourcesStillParticipate() = runTest {
        var loads = 0
        val engine = TranslationSearch(load = { loads++; fixture(it, listOf("alpha")) })
        repeat(2) { engine.search(listOf("source"), "alpha", 1) }
        assertEquals(1, loads)
        engine.keepOnly(emptySet())
        engine.search(listOf("source"), "alpha", 1)
        assertEquals(2, loads)
        val uncached = TranslationSearch(load = { fixture(it, listOf("alpha")) }, maxCachedCharacters = 0)
        assertEquals(2, uncached.search(listOf("one", "two"), "alpha", 10).total)
    }

    @Test
    fun cacheBudgetIncludesTheImportedMarkupAsWellAsDisplayAndSearchText() = runTest {
        var loads = 0
        val engine = TranslationSearch(load = { loads++; fixture(it, listOf("<b>alpha</b>")) }, maxCachedCharacters = 2_000)
        repeat(2) { assertEquals(1, engine.search(listOf("source"), "alpha", 1).total) }
        assertEquals(2, loads)
    }

    // A sequential scan larger than the cache used to evict every source before its next use.
    @Test
    fun largeSourceSetsReuseTheirWarmSubsetInsteadOfCyclingEveryEntry() = runTest {
        var loads = 0
        val engine = TranslationSearch(load = { loads++; fixture(it, listOf("alpha")) }, maxCachedCharacters = 3_200)
        repeat(3) { assertEquals(3, engine.search(listOf("a", "b", "c"), "alpha", 10).total) }
        assertEquals(5, loads)
        engine.keepOnly(setOf("a"))
        engine.search(listOf("b", "c"), "alpha", 10)
        assertEquals(7, loads)
    }

    // An oversized source must never displace warm entries that fit.
    @Test
    fun oversizedSourcesDoNotEvictRetainedSources() = runTest {
        var loads = 0
        val engine = TranslationSearch(load = { id -> loads++; fixture(id, listOf(if (id == "b") "alpha ".repeat(100) else "alpha")) }, maxCachedCharacters = 1_600)
        repeat(3) { assertEquals(2, engine.search(listOf("a", "b"), "alpha", 10).total) }
        assertEquals(4, loads)
    }

    @Test
    fun cancellationReleasesTheLockForTheNextQuery() = runTest {
        val started = CompletableDeferred<Unit>()
        val waiting = CompletableDeferred<Translation>()
        var loads = 0
        val engine = TranslationSearch(load = {
            loads++
            if (loads == 1) { started.complete(Unit); waiting.await() } else fixture(it, listOf("alpha"))
        })
        val first = async { engine.search(listOf("source"), "alpha", 1) }
        started.await()
        first.cancelAndJoin()
        assertEquals(1, engine.search(listOf("source"), "alpha", 1).total)
    }

    @Test
    fun invalidRequestsAndMismatchedSourcesFailExplicitly() = runTest {
        val engine = TranslationSearch(load = { fixture("different", listOf("alpha")) })
        assertFailsWith<IllegalArgumentException> { engine.search(listOf("a", "a"), "alpha", 1) }
        assertFailsWith<IllegalArgumentException> { engine.search(listOf("a"), "alpha", 0) }
        assertFailsWith<IllegalStateException> { engine.search(listOf("a"), "alpha", 1) }
    }
}
