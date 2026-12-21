package com.example.quran.core.download.install.store

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.model.PackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Benefit 9/10: overlapping packs must neither refetch verified bytes nor delete each other's files. Every fixture is synthetic binary data. */
class SharedFilesTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val common = byteArrayOf(0, 1, 2)
    private val extra = byteArrayOf(3, 4)
    private val served = mutableMapOf("https://files.test/common.bin" to common, "https://files.test/extra.bin" to extra)
    private val fetcher = FakeFetcher(files, served)
    private val installer = PackInstaller(fetcher, store, files)
    private val whole = testPack("common.bin" to common, "extra.bin" to extra, id = "test:whole")
    private val subset = testPack("common.bin" to common, id = "test:subset")

    @AfterTest
    fun cleanUp() {
        runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        files.deleteRecursively(root, mustExist = false)
    }

    @Test
    fun availabilityDoesNotCreateUnrequestedOwnershipAndSharedDataIsFetchedOnce() = runBlocking {
        installer.install(whole) {}
        assertTrue(store.isReady(subset))
        assertFalse(store.owns(subset))
        fetcher.requests.clear()
        installer.install(subset) {}
        assertTrue(fetcher.requests.isEmpty())
        assertTrue(store.owns(subset))
        store.remove(whole)
        assertTrue(store.isReady(subset))
        assertFalse(store.isReady(whole))
        assertContentEquals(common, files.read(store.pathOf(subset.files.single())) { readByteArray() })
        store.remove(subset)
        assertFalse(files.exists(store.pathOf(subset.files.single())))
    }

    @Test
    fun anUnfinishedClaimPinsItsCachedFilesUntilItIsContinuedOrDiscarded() = runBlocking {
        installer.install(subset) {}
        served.remove("https://files.test/extra.bin")
        assertFailsWith<DownloadFailure.ServerSaid> { installer.install(whole) {} }
        assertTrue(store.hasClaim(whole))
        store.remove(subset)
        assertTrue(files.exists(store.pathOf(subset.files.single())))
        assertFalse(store.isReady(whole))
        served["https://files.test/extra.bin"] = extra
        fetcher.requests.clear()
        installer.install(whole) {}
        assertEquals(listOf("https://files.test/extra.bin"), fetcher.requests.map { it.url })
        assertTrue(store.isReady(whole))
    }

    @Test
    fun conflictingCataloguesCannotReplaceAnotherPacksFile() = runBlocking {
        installer.install(subset) {}
        val changed = testPack("common.bin" to byteArrayOf(9, 8, 7), id = "test:different")
        val failure = assertFailsWith<IllegalStateException> { installer.install(changed) {} }
        assertTrue(failure.message!!.contains("identity conflict"))
        assertTrue(store.isReady(subset))
        assertContentEquals(common, files.read(store.pathOf(subset.files.single())) { readByteArray() })
    }

    @Test
    fun corruptSharedDataInvalidatesBothOwnersAndIndirectBorrowers() = runBlocking {
        installer.install(whole) {}
        installer.install(subset) {}
        val indirect = testPack("extra.bin" to extra, id = "test:indirect")
        val center = DownloadCenter(listOf(whole, subset, indirect), installer, store, scope)
        assertEquals(PackState.Ready, center.stateOf(indirect.id))
        files.write(store.pathOf(subset.files.single())) { write(byteArrayOf(9, 8, 7)) }
        assertFailsWith<DownloadFailure.ChangedAtSource> { store.readVerified(subset, subset.files.single()) }
        withTimeout(10_000) { center.states.first { states -> states.values.all { it == PackState.NotYet } } }
        assertFalse(store.isReady(whole))
        assertFalse(store.isReady(subset))
        assertFalse(store.isReady(indirect))
    }

    /** Benefit 8/10: a zero-byte request is still cancellable after restart; an invisible claim must not retain another pack's data forever. */
    @Test
    fun aZeroByteRequestSurvivesRestartAndCanBeDiscarded() = runBlocking {
        val noRoom = PackInstaller(fetcher, store, files) { 0 }
        assertFailsWith<DownloadFailure.NoRoom> { noRoom.install(subset) {} }
        val center = DownloadCenter(listOf(subset), installer, store, scope)
        assertEquals(PackState.Paused(0), center.stateOf(subset.id))
        center.discard(subset.id)
        withTimeout(10_000) { while (store.hasClaim(subset)) kotlinx.coroutines.delay(10) }
        assertFalse(store.hasClaim(subset))
        assertEquals(PackState.NotYet, center.stateOf(subset.id))
    }
}
