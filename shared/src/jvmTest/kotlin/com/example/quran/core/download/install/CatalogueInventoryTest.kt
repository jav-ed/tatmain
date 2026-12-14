package com.example.quran.core.download.install

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.download.model.PackState
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Benefit 9/10: batching must preserve receipt identity, borrowed availability and unfinished requests after restart. Synthetic binary only. */
class CatalogueInventoryTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val common = byteArrayOf(1, 2, 3)
    private val extra = byteArrayOf(4, 5)
    private val whole = testPack("common.bin" to common, "extra.bin" to extra, id = "test:whole")
    private val subset = testPack("common.bin" to common, id = "test:subset")
    private val installer = PackInstaller(FakeFetcher(files, mutableMapOf("https://files.test/common.bin" to common, "https://files.test/extra.bin" to extra)), store, files)

    @AfterTest
    fun cleanUp() = files.deleteRecursively(root, mustExist = false)

    @Test
    fun storageCountsReceiptsOnlyEvenWhenOtherPacksArePlayable() = runBlocking {
        installer.install(whole) {}
        val included = testPack("included.bin" to extra, id = "test:included")
        val (_, available) = store.availability(listOf(whole, subset, included), setOf(included.id))
        assertEquals(setOf(whole.id, subset.id, included.id), available.byKind.getValue(whole.kind))
        assertEquals(listOf(whole), available.downloaded)
    }

    @Test
    fun ownedReadyWinsButQueuedAndClaimedBorrowersStayPaused() = runBlocking {
        installer.install(whole) {}
        val queued = testPack("common.bin" to common, id = "test:queued")
        val claimed = testPack("common.bin" to common, id = "test:claimed")
        store.claim(claimed)
        store.saveQueue(listOf(whole.id, queued.id))
        val (_, states) = store.catalogueStates(listOf(whole, subset, queued, claimed))
        assertEquals(mapOf(whole.id to PackState.Ready, subset.id to PackState.Ready,
            queued.id to PackState.Paused(0), claimed.id to PackState.Paused(0)), states)
        assertEquals(false, store.owns(subset))
        assertEquals(listOf(whole.id, queued.id), store.savedQueue())
    }

    @Test
    fun partialInputSurvivesWithoutAQueueOrClaimAndLooseFilesStayUnrequested() = runBlocking {
        val staging = store.stagingOf(subset)
        files.createDirectories(staging)
        files.write(staging / "0.part") { write(common.copyOf(2)) }
        val loose = testPack("loose.bin" to extra, id = "test:loose")
        val final = store.pathOf(loose.files.single())
        files.createDirectories(final.parent!!)
        files.write(final) { write(extra) }
        assertEquals(mapOf(subset.id to PackState.Paused(2), loose.id to PackState.NotYet), store.catalogueStates(listOf(subset, loose)).second)
    }

    @Test
    fun exactReceiptOrderAndChangedIdentityRemainRequired() = runBlocking {
        installer.install(whole) {}
        val reordered = testPack("extra.bin" to extra, "common.bin" to common, id = whole.id)
        val changed = testPack("common.bin" to byteArrayOf(9, 8, 7), id = "test:changed")
        assertEquals(PackState.NotYet, store.catalogueStates(listOf(reordered)).second.getValue(reordered.id))
        assertEquals(PackState.NotYet, store.catalogueStates(listOf(changed)).second.getValue(changed.id))
        assertEquals(PackState.Ready, store.catalogueStates(listOf(whole)).second.getValue(whole.id))
    }

    @Test
    fun aLaterSnapshotSeesMissingFilesAndRemovedReceipts() = runBlocking {
        installer.install(whole) {}
        assertEquals(PackState.Ready, store.catalogueStates(listOf(subset)).second.getValue(subset.id))
        files.delete(store.pathOf(whole.files.last()))
        assertEquals(mapOf(whole.id to PackState.NotYet, subset.id to PackState.Ready), store.catalogueStates(listOf(whole, subset)).second)
        store.remove(whole)
        assertEquals(PackState.NotYet, store.catalogueStates(listOf(subset)).second.getValue(subset.id))
    }
}
