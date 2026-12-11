package com.example.quran.feature.reciters

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.marks.MarkKind
import com.example.quran.core.design.marks.markKindOf
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.model.PackState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReciterWordsTest {
    private fun pack(id: String, bytes: Long) = DownloadPack(
        id = id, kind = AssetKind.Recitation, title = id, detail = "Mishary Alafasy", provider = DataProvider.IslamicNetwork, license = License.Recitation,
        files = listOf(PackFile("https://files.test/$id", "Audio/x/$id", "a".repeat(64), bytes)),
    )

    @Test
    fun aSourceThatNamesNoRecitationIsToldByHowTheRecordingIsCutAndNothingIsFilledIn() {
        assertEquals("Ayah by ayah", Reciters.Alafasy.listLine())
        assertEquals("Rewayat Hafs A'n Assem - Murattal", Reciters.RaadAlKurdi.listLine())
    }

    @Test
    fun theFollowAlongLineSaysWhereTheAyahIsMarkedWhenMostSurahsHaveNoTimes() {
        fun line(without: Set<Int>) = Reciters.RaadAlKurdi.copy(shape = AudioShape.PerSurah(without)).followsAlongLine()
        assertEquals("The ayah that is recited is marked as it is heard.", line(emptySet()))
        assertEquals("The ayah that is recited is marked as it is heard, except in one surah whose times do not fit its recording.", line(setOf(23)))
        assertEquals("The ayah that is recited is marked as it is heard, except in 3 surahs whose times do not fit their recording.", line(setOf(1, 2, 3)))
        // Ten voices have a table with one row too many in nearly every surah: two of them follow along, the sentence must not lead with "except in 112".
        assertEquals("The ayah that is recited is marked as it is heard in 2 surahs; the others play as one continuous recording.", line((3..114).toSet()))
        assertEquals("The ayah that is recited is marked as it is heard in one surah; the others play as one continuous recording.", line((2..114).toSet()))
        assertEquals("Each surah plays as one continuous recording. Ayah follow-along is unavailable for this recording.", line((1..114).toSet()))
        // A voice with QUD's times lights the word too, and says so.
        val qud = Reciters.Muaiqly
        assertEquals("The ayah that is recited is marked as it is heard. The word that is recited lights up too.", qud.followsAlongLine())
        assertEquals("Ayah and word times by QUD Technologies", qud.timesLine())
    }

    @Test
    fun theLineOfARecitationOnThePhoneSaysWhatIsHereAndWhatItCosts() {
        assertEquals("Not on this phone · 860.0 MB", onPhoneLine(0, 114, 860_000_000, offered = true))
        assertEquals("12 of 114 surahs on this phone", onPhoneLine(12, 114, 860_000_000, offered = true))
        assertEquals("The whole recitation is on this phone", onPhoneLine(114, 114, 860_000_000, offered = true))
        assertEquals("Not offered for download yet", onPhoneLine(0, 0, 0, offered = false))
    }

    @Test
    fun theWholeRecitationReportsRunningDoneAndWhatIsLeft() {
        val packs = listOf(pack("a", 1_000_000), pack("b", 3_000_000), pack("c", 1_000_000))
        assertEquals("3 surahs to get · up to 5.0 MB", wholeLine(listOf(PackState.NotYet, PackState.NotYet, PackState.NotYet), packs))
        assertEquals("All 3 surahs are on this phone", wholeLine(listOf(PackState.Ready, PackState.Ready, PackState.Ready), packs))
        assertEquals("Getting the recitation: 1 of 3 surahs are here", wholeLine(listOf(PackState.Ready, PackState.Waiting, PackState.Working(InstallProgress.Starting)), packs))
        assertEquals("2 surahs to get · up to 4.0 MB", wholeLine(listOf(PackState.Ready, PackState.NotYet, PackState.Paused(0)), packs))
    }

    @Test
    fun theWholeFractionCountsReadyFilesRunningBytesAndWhatAStoppedOneKept() {
        val packs = listOf(pack("a", 1_000), pack("b", 3_000), pack("c", 1_000))
        val states = listOf(PackState.Ready, PackState.Working(InstallProgress.Fetching(done = 1_500, total = 3_000, fileNumber = 1, fileCount = 1)), PackState.Paused(500))
        assertEquals(0.6f, wholeFraction(states, packs))
        assertEquals(0f, wholeFraction(listOf(PackState.NotYet, PackState.NotYet, PackState.NotYet), packs))
    }

    @Test
    fun eachReciterHasTheMarkOfItsPlaceInTheListSoNeighboursNeverShareOne() {
        val kinds = Reciters.all.map { markKindOf(it) }
        assertEquals(kinds.size.coerceAtMost(MarkKind.entries.size), kinds.take(MarkKind.entries.size).toSet().size)
        assertEquals(MarkKind.entries[0], markKindOf(Reciters.all.first()))
    }

    @Test
    fun aReciterThatIsNotInTheListHasNoMark() {
        val stranger = Reciters.Alafasy.copy(id = "ar.stranger", name = "Someone Else")
        assertTrue(assertFailsWith<IllegalArgumentException> { markKindOf(stranger) }.message!!.contains("not in Reciters.all"))
    }
}
