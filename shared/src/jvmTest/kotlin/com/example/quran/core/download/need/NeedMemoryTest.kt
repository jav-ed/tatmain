package com.example.quran.core.download.need

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NeedMemoryTest {
    private fun pack(id: String) = DownloadPack(
        id = id, kind = AssetKind.Picture, titleWords = { id }, detailWords = { "1 photograph" }, provider = DataProvider.Commons, license = License.Photographs,
        files = listOf(PackFile("https://files.test/$id", "Pictures/$id", "a".repeat(64), 10)),
    )

    @Test
    fun onlyWhatTheReaderNeverStartedIsAskedFor() {
        val need = ResourceNeed("photos", listOf("new", "running", "here", "stopped", "failed").map(::pack))
        val states = mapOf(
            "new" to PackState.NotYet, "running" to PackState.Waiting, "here" to PackState.Ready,
            "stopped" to PackState.Paused(keptBytes = 4), "failed" to PackState.Failed(DownloadFailure.Other(RuntimeException("test"))),
        )

        assertEquals(listOf("new"), need.missing(states).map { it.id })
    }

    @Test
    fun aDeclinedAskStaysQuietUntilSomethingNewIsMissing() {
        val need = ResourceNeed("photos", listOf("a", "b", "c").map(::pack))
        val declined = NeedMemory().declining(need, need.packs.take(2))

        assertTrue(declined.isQuiet(need, need.packs.take(2)))
        assertFalse(declined.isQuiet(need, need.packs), "a pack added later is a new thing to ask about once")
    }

    @Test
    fun decliningOneNeedNeverSilencesAnother() {
        val photos = ResourceNeed("photos", listOf(pack("a")))
        val voices = ResourceNeed("voices", listOf(pack("a")))
        val declined = NeedMemory().declining(photos, photos.packs)

        assertTrue(declined.isQuiet(photos, photos.packs))
        assertFalse(declined.isQuiet(voices, voices.packs))
    }
}
