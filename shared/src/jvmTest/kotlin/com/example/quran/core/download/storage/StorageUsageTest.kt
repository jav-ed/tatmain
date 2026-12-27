package com.example.quran.core.download.storage

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import kotlin.test.Test
import kotlin.test.assertEquals

class StorageUsageTest {
    private val hash = "a".repeat(64)

    private fun pack(id: String, kind: AssetKind, vararg files: Pair<String, Long>) = DownloadPack(
        id = id, kind = kind, titleWords = { id }, detailWords = { "Test" }, provider = DataProvider.Tanzil, license = License.TanzilTranslation,
        files = files.map { (path, bytes) -> PackFile("https://files.test/$path", path, hash, bytes) },
    )

    @Test
    fun everyKindIsListedAndNothingDownloadedIsZero() {
        val split = storageByKind(emptyList())

        assertEquals(AssetKind.entries.toSet(), split.keys)
        assertEquals(0L, split.values.sum())
    }

    @Test
    fun aFileSharedAcrossKindsIsCountedOnceUnderTheFirstKind() {
        val translation = pack("t", AssetKind.Translation, "Downloads/shared.bin" to 100L, "Downloads/own.bin" to 10L)
        val picture = pack("p", AssetKind.Picture, "Downloads/shared.bin" to 100L, "Downloads/photo.webp" to 5L)

        val split = storageByKind(listOf(picture, translation))

        assertEquals(110L, split.getValue(AssetKind.Translation))
        assertEquals(5L, split.getValue(AssetKind.Picture))
        assertEquals(115L, split.values.sum())
    }
}
