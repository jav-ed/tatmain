package com.example.quran.core.model

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.testing.AssetFiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SavedAyahIndexTest {
    private val metadata = TanzilMetadataParser.parse(AssetFiles.text("Text/Tanzil/quran-data.xml"))

    @Test
    fun overlappingPassagesAndSeparateSurahsMatchTheOriginalLookup() {
        val saved = setOf("1:2-5", "1:4-6", "2:4", "2:6-9", "114:6").map(SavedPassage::parse).toSet()
        val index = SavedAyahIndex(saved, metadata)
        for (surah in 1..SURAH_COUNT) for (ayah in 1..metadata.surah(surah).ayahCount) {
            val ref = AyahRef(surah, ayah)
            assertEquals(saved.containsAyah(ref), ref in index, "Saved mark at $ref")
        }
        assertFailsWith<IllegalStateException> { SavedAyahIndex(setOf(SavedPassage.parse("1:1-8")), metadata) }
    }
}
