package com.example.quran.feature.translation

import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.model.translation.TranslationChoice
import kotlin.test.*

class LanguageIndexTest {
    @Test
    fun oneEntryPerEditionWithOfflineCopiesAndSeparateReadingAids() {
        val packs = TranslationPacks.parse(listOf(
            "en.one|English|A", "en.two|English|B", "fr.three|French|C",
            "en.transliteration|English|D", "tr.transliteration|Turkish|E",
        ).joinToString("\n") { "translation|$it|Some Name|date|123|https://tanzil.net/trans/${it.substringBefore('|')}" })
        val index = LanguageIndex(listOf(TranslationChoice("en.one", "English", "A")), packs)
        val english = index.languages.first { it.matchesDevice("en") }
        assertEquals(2, english.editions.size)
        assertTrue(english.offline)
        assertEquals("1 offline · 1 to download", english.summary(null))
        assertEquals("B", index.search("English B").single().summary(null))
        assertEquals(listOf("English", "Turkish"), index.aids.map { it.choice.language })
        val remote = index.search("FRE name").single()
        assertTrue(remote.matchesDevice("fr"))
        assertFalse(remote.offline)
        assertTrue(index.search("Turkish").isEmpty())
    }
}
