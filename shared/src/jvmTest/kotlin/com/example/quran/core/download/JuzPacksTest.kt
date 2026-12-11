package com.example.quran.core.download

import com.example.quran.core.audio.Reciters
import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.SurahInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Benefit 9/10: boundary errors overdownload long surahs or omit playable audio. Structural fixtures contain no Quran text. */
class JuzPacksTest {
    private val reciter = Reciters.Alafasy
    private val metadata = QuranMetadata(
        (1..114).map { SurahInfo(it, 5, "", "Fixture $it", "", RevelationPlace.Meccan, it, 0) },
        listOf(AyahRef(1, 1), AyahRef(2, 3), AyahRef(114, 4)),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
    )
    private val surahs = (1..114).map { surah ->
        DownloadPack(
            RecitationPacks.packId(reciter.id, surah), AssetKind.Recitation, "Fixture $surah", reciter.name,
            reciter.source.provider, License.Recitation,
            (1..5).map { ayah ->
                val name = reciter.fileName(AyahRef(surah, ayah))
                val host = if (surah == 2 && ayah == 4) "mp3quran.net" else "files.test"
                PackFile("https://$host/$name", "Audio/${reciter.folder}/$name", sha256(byteArrayOf(surah.toByte(), ayah.toByte())), 2)
            },
            alsoFrom = if (surah == 2) DataProvider.MP3Quran else null,
        )
    }

    @Test
    fun boundariesKeepOnlyTheRequiredAyahsAndReuseOriginalFileObjects() {
        val packs = JuzPacks.packsOf(reciter, metadata, surahs)
        assertEquals(3, packs.size)
        assertEquals(surahs[0].files + surahs[1].files.take(2), packs[0].files)
        assertSame(surahs[0].files.first(), packs[0].files.first())
        assertEquals(listOf("114004.mp3", "114005.mp3"), packs[2].files.map { it.path.substringAfterLast('/') })
        assertEquals(null, packs[0].alsoFrom)
        assertEquals(DataProvider.MP3Quran, packs[1].alsoFrom)
        assertEquals(null, packs[2].alsoFrom)
    }

    @Test
    fun aMiddleJuzKeepsOneOriginalLeadInWithoutOtherAyahsOutsideItsSpan() {
        val pack = JuzPacks.packsOf(reciter, metadata, surahs)[1]
        assertSame(surahs[0].files.first(), pack.files.first())
        assertSame(surahs[1].files[2], pack.files[1])
        assertSame(surahs[113].files[2], pack.files.last())
        assertEquals(1, pack.files.count { it.path.endsWith("/001001.mp3") })
        assertTrue(pack.files.none { it.path.endsWith("/002002.mp3") || it.path.endsWith("/114004.mp3") })
    }

    @Test
    fun aMisplacedCatalogueFileStopsWithItsExpectedAndActualPaths() {
        val broken = surahs.mapIndexed { index, pack ->
            if (index != 1) pack else DownloadPack(pack.id, pack.kind, pack.title, pack.detail, pack.provider, pack.license,
                listOf(PackFile(pack.files[0].url, "Audio/wrong/002001.mp3", pack.files[0].sha256, 2)) + pack.files.drop(1))
        }
        val error = assertFailsWith<IllegalArgumentException> { JuzPacks.packsOf(reciter, metadata, broken) }
        assertTrue(error.message!!.contains("expected=Audio/${reciter.folder}/002001.mp3"))
        assertTrue(error.message!!.contains("actual=Audio/wrong/002001.mp3"))
    }
}
