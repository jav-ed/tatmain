package com.example.quran.feature.downloads.kind

import com.example.quran.core.download.askWords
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

class PickSelectionTest {
    private fun pack(id: String, bytes: Long, provider: DataProvider = DataProvider.Tanzil) = DownloadPack(
        id = id, kind = AssetKind.Translation, titleWords = { id }, detailWords = { "Test" }, provider = provider, license = License.TanzilTranslation,
        files = listOf(PackFile("https://files.test/$id", "Downloads/$id", "a".repeat(64), bytes)),
    )

    @Test
    fun selectAllTouchesOnlyWhatIsInViewAndLeavingForgetsEveryTick() {
        val pick = PickSelection(picking = true, chosen = setOf("hidden"))

        pick.setAll(listOf("a", "b"), on = true)
        assertEquals(setOf("hidden", "a", "b"), pick.chosen)
        pick.setAll(listOf("a"), on = false)
        assertEquals(setOf("hidden", "b"), pick.chosen)

        pick.stop()
        assertFalse(pick.picking)
        assertEquals(emptySet(), pick.chosen)
    }

    @Test
    fun aPackThatStartedMeanwhileIsNotAskedForTwice() {
        val packs = listOf("new", "running", "here", "stopped", "failed").map { pack(it, 10) }
        val states = mapOf(
            "new" to PackState.NotYet,
            "running" to PackState.Waiting,
            "here" to PackState.Ready,
            "stopped" to PackState.Paused(keptBytes = 4),
            "failed" to PackState.Failed(DownloadFailure.Other(RuntimeException("test"))),
        )
        val pick = PickSelection(picking = true, chosen = packs.map { it.id }.toSet())

        assertEquals(listOf("new", "stopped", "failed"), pick.picked(packs, states).map { it.id })
    }

    @Test
    fun theAskNamesCountSizeAndEverySourceOnce() {
        val packs = listOf(pack("a", 100), pack("b", 120), pack("c", 80, DataProvider.Commons))

        assertEquals(
            "3 translations from Tanzil (tanzil.net) and Wikimedia Commons (commons.wikimedia.org). Delivered from files.test.",
            packs.askWords(),
        )
    }
}
