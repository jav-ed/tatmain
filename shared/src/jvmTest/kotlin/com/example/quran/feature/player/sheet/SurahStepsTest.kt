package com.example.quran.feature.player.sheet

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.feature.player.sheet.pages.SurahSteps
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The surahs before and after the one that plays, from the real metadata. */
class SurahStepsTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    @Test
    fun theFirstSurahHasNoPreviousAndTheLastHasNoNext() {
        assertNull(SurahSteps.of(metadata, 1).previous)
        assertEquals(2, SurahSteps.of(metadata, 1).next?.number)
        assertEquals(113, SurahSteps.of(metadata, 114).previous?.number)
        assertNull(SurahSteps.of(metadata, 114).next)
    }
}
