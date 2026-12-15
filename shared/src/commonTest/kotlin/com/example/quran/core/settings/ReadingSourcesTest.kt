package com.example.quran.core.settings

import kotlin.test.*

class ReadingSourcesTest {
    @Test
    fun arabicOnlyAndReenablingTheLastReadingAidKeepTheReaderUsable() {
        val arabic = ReadingSettings(layout = ReaderLayout.TranslationOnly).withReadingSource(null)
        assertEquals(ReaderLayout.ArabicOnly, arabic.layout)
        assertEquals(ReaderLayout.Stacked, arabic.withReadingSource("en.sahih").layout)
        val withAid = arabic.toggleReadingAid("en.transliteration")
        assertEquals(ReaderLayout.Stacked, withAid.layout)
        assertEquals(arabic, withAid.toggleReadingAid("en.transliteration"))
    }

    @Test
    fun anOldPrimaryAidSurvivesAChangeOfLanguageWithoutDuplicates() {
        val aid = "en.transliteration"
        val previous = ReadingSettings(translationId = aid, extraTranslationIds = listOf("en.sahih", "de.aburida"))
        val next = previous.withReadingSource("de.aburida")
        assertEquals(listOf("de.aburida", aid), next.shownTranslationIds)
        assertEquals(next, next.withReadingSource(aid))
        assertTrue(next.withReadingSource(null).shownTranslationIds.isEmpty())
    }

    @Test
    fun addingAnAidNeverEvictsAnotherChoice() {
        val full = ReadingSettings(extraTranslationIds = listOf("de.aburida", "ur.jalandhry"))
        assertFailsWith<IllegalStateException> { full.withReadingSource("en.transliteration") }
        val aidOnly = ReadingSettings(translationId = null).withReadingSource("en.transliteration")
        assertNull(aidOnly.primaryTranslation)
        assertEquals(listOf("en.sahih", "en.transliteration"), aidOnly.withReadingSource("en.sahih").shownTranslationIds)
    }
}
