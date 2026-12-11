package com.example.quran.feature.downloads.hub

import com.example.quran.core.download.model.AssetKind
import kotlin.test.Test
import kotlin.test.assertEquals

class StorageSegmentsTest {
    private fun sizes(vararg pairs: Pair<AssetKind, Long>) = AssetKind.entries.associateWith { 0L } + pairs

    @Test
    fun nothingDownloadedHasNoParts() {
        assertEquals(emptyList(), storageSegments(sizes()).map { it.name })
    }

    @Test
    fun theTwoLargestKindsAreNamedAndTheRestIsOneHeap() {
        val parts = storageSegments(sizes(AssetKind.Recitation to 312L, AssetKind.Translation to 30L, AssetKind.Font to 5L, AssetKind.Adhan to 1L))

        assertEquals(listOf("Recitations", "Translations", "Everything else"), parts.map { it.name })
        assertEquals(listOf(312L, 30L, 6L), parts.map { it.bytes })
        assertEquals(listOf(SegmentTone.Main, SegmentTone.Second, SegmentTone.Rest), parts.map { it.tone })
    }

    @Test
    fun aSingleLeftoverKindKeepsItsName() {
        val parts = storageSegments(sizes(AssetKind.Recitation to 9L, AssetKind.Translation to 5L, AssetKind.Font to 2L))

        assertEquals(listOf("Recitations", "Translations", "Fonts"), parts.map { it.name })
    }
}
