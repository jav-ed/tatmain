package com.example.quran.core.download.install

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.download.transfer.DownloadFailure
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The queue: one pack at a time in the order asked, a pause that keeps what arrived, a failure that can be tried again, a restart that remembers. */
class DownloadCenterTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)
    private val one = ByteArray(4000) { it.toByte() }
    private val two = ByteArray(2500) { (it * 3).toByte() }
    private val served = mutableMapOf("https://files.test/one" to one, "https://files.test/two" to two)
    private val fetcher = FakeFetcher(files, served)
    private val packOne = testPack("one" to one, id = "test:one")
    private val packTwo = testPack("two" to two, id = "test:two")
    // The center is called from one thread, the main one (DownloadCenter): its worker and the test's own calls share this one thread, as in the app. With the worker
    // on Dispatchers.Default and the calls on the test thread, two saves of the queue met and one found the other's temporary file gone (2026-12-02).
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + main)

    /** Runs [block] on the center's thread and waits for it. */
    private fun <T> onMain(block: () -> T): T = runBlocking(main) { block() }

    @AfterTest
    fun cleanUp() {
        runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
        main.close()
        files.deleteRecursively(root, mustExist = false)
    }

    private fun center(builtIn: Set<String> = emptySet()) = DownloadCenter(listOf(packOne, packTwo), PackInstaller(fetcher, store, files), store, scope, builtIn)

    private fun DownloadCenter.await(id: String, matches: (PackState) -> Boolean): PackState = runBlocking { withTimeout(10_000) { states.first { matches(it.getValue(id)) }.getValue(id) } }

    @Test
    fun everyPackStartsNotYetAndABuiltInOneIsReady() {
        val center = center(builtIn = setOf("test:one"))
        assertEquals(PackState.Ready, center.stateOf("test:one"))
        assertEquals(PackState.NotYet, center.stateOf("test:two"))
        assertFailsWith<IllegalStateException> { center.remove("test:one") }
    }

    @Test
    fun aPackThatIsInstalledIsSaidOnceAndOneThatWasAlreadyThereNever() {
        val center = center(builtIn = setOf("test:one"))
        val said = mutableListOf<String>()
        // Collecting starts before the pack is asked for, because nothing is kept for a late listener.
        val listening = CompletableDeferred<Unit>()
        val listener = scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            listening.complete(Unit)
            center.arrived.collect { said += it.id }
        }
        runBlocking { listening.await() }
        onMain { center.get("test:two") }
        center.await("test:two") { it == PackState.Ready }
        runBlocking { withTimeout(10_000) { while (said.isEmpty()) kotlinx.coroutines.delay(10) } }
        listener.cancel()
        assertEquals(listOf("test:two"), said)
    }

    @Test
    fun packsRunOneAtATimeInTheOrderAsked() {
        val gate = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { url -> if (url.endsWith("one")) gate.await() }
        val center = center()
        onMain { center.get("test:one") }
        onMain { center.get("test:two") }
        center.await("test:one") { it is PackState.Working }
        assertEquals(PackState.Waiting, center.stateOf("test:two"))
        gate.complete(Unit)
        center.await("test:one") { it == PackState.Ready }
        center.await("test:two") { it == PackState.Ready }
        assertEquals(listOf("https://files.test/one", "https://files.test/two"), fetcher.requests.map { it.url })
        assertTrue(store.isReady(packOne) && store.isReady(packTwo))
    }

    @Test
    fun deletingAnInstalledFileRefreshesAvailabilityEvenWithoutAQueueChange() {
        val center = center()
        val available = center.availableIds(AssetKind.Translation)
        onMain { center.get(packOne.id) }
        center.await(packOne.id) { it == PackState.Ready }
        runBlocking { withTimeout(10_000) { available.first { packOne.id in it } } }
        files.delete(store.pathOf(packOne.files.single()))
        onMain { center.recheck(packOne.id) }
        runBlocking { withTimeout(10_000) { available.first { packOne.id !in it } } }
        assertEquals(PackState.NotYet, center.stateOf(packOne.id))
    }

    @Test
    fun bulkRequestsKeepTheFirstOccurrenceAndPauseTogether() {
        val gate = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { gate.await() }
        val center = center()
        val ids = listOf(packTwo.id, packOne.id)
        onMain {
            assertFailsWith<IllegalStateException> { center.getAll(ids + "unknown") }
            assertEquals(PackState.NotYet, center.stateOf(packTwo.id))
            center.getAll(ids + packTwo.id)
            assertEquals(ids, store.savedQueue())
        }
        center.await(packTwo.id) { it is PackState.Working }
        onMain { center.pauseAll(ids) }
        assertEquals(ids.map { PackState.Paused(0) }, ids.map(center::stateOf))
        gate.complete(Unit)
        onMain { center.getAll(ids) }
        center.await(packOne.id) { it == PackState.Ready }
        assertEquals(PackState.Ready, center.stateOf(packTwo.id))
    }

    @Test
    fun aPausedPackKeepsWhatArrivedAndContinuesFromIt() {
        fetcher.cutAfter = 1500
        val center = center()
        onMain { center.get("test:one") }
        // The cut drops the connection once: the pack fails with what arrived kept, and one tap continues it.
        assertIs<DownloadFailure.NoConnection>((center.await("test:one") { it is PackState.Failed } as PackState.Failed).failure)
        onMain { center.get("test:one") }
        center.await("test:one") { it == PackState.Ready }
        assertEquals(1500, fetcher.requests[1].resumeFrom)
    }

    @Test
    fun pausingARunningPackStopsItAndKeepsItsFiles() {
        val started = CompletableDeferred<Unit>()
        val hold = CompletableDeferred<Unit>()
        fetcher.cutAfter = 1000
        fetcher.beforeAnswer = { started.complete(Unit); if (!hold.isCompleted) hold.await() }
        val center = center()
        onMain { center.get("test:one") }
        runBlocking { withTimeout(10_000) { started.await() } }
        onMain { center.pause("test:one") }
        assertEquals(PackState.Paused(0), center.stateOf("test:one"))
        hold.complete(Unit)
        // Asked for again, it runs to the end.
        fetcher.beforeAnswer = {}
        fetcher.cutAfter = null
        onMain { center.get("test:one") }
        center.await("test:one") { it == PackState.Ready }
    }

    @Test
    fun aFailedPackCanBeAskedForAgainAndAChangedFileFailsWithoutInstalling() {
        served["https://files.test/two"] = two.copyOf().also { it[0] = 99 }
        val center = center()
        onMain { center.get("test:two") }
        val failed = center.await("test:two") { it is PackState.Failed } as PackState.Failed
        assertIs<DownloadFailure.ChangedAtSource>(failed.failure)
        assertFalse(store.isReady(packTwo))
        served["https://files.test/two"] = two
        onMain { center.get("test:two") }
        center.await("test:two") { it == PackState.Ready }
    }

    @Test
    fun aRestartRemembersWhatWasAskedForAndWhatIsOnThePhone() {
        fetcher.cutAfter = 1500
        val first = center()
        onMain { first.get("test:one") }
        onMain { first.get("test:two") }
        first.await("test:two") { it == PackState.Ready }
        // The first pack failed halfway (the cut), the second is ready. A new center on the same folder shows exactly that.
        val again = center()
        assertEquals(PackState.Paused(1500), again.stateOf("test:one"))
        assertEquals(PackState.Ready, again.stateOf("test:two"))
    }

    @Test
    fun removingAnInstalledPackAndDiscardingAStoppedOneLeavesNothing() {
        val center = center()
        onMain { center.get("test:two") }
        center.await("test:two") { it == PackState.Ready }
        onMain { center.remove("test:two") }
        center.await("test:two") { it == PackState.NotYet }
        assertEquals(PackState.NotYet, center.stateOf("test:two"))
        assertFalse(files.exists(root / "Downloads/test/two"))

        fetcher.cutAfter = 800
        onMain { center.get("test:one") }
        center.await("test:one") { it is PackState.Failed }
        assertEquals(800, store.keptBytes(packOne))
        onMain { center.discard("test:one") }
        assertEquals(PackState.NotYet, center.stateOf("test:one"))
        runBlocking { withTimeout(10_000) { while (files.exists(store.stagingOf(packOne))) kotlinx.coroutines.delay(10) } }
        assertEquals(0, store.keptBytes(packOne))
    }

    @Test
    fun aSelectedInstalledResourceIsProtectedButItsFailedRecoveryCanBeCancelled() {
        // 9/10: any download screen must respect an active font; cancelling an unfinished recovery must remain possible offline.
        val center = center()
        onMain { center.get("test:two") }
        center.await("test:two") { it == PackState.Ready }
        onMain { center.protect(mapOf("test:two" to "Choose a replacement font", "test:one" to "Saved font is missing")) }
        assertFailsWith<IllegalStateException> { center.remove("test:two") }
        assertFailsWith<IllegalStateException> { center.discard("test:two") }
        assertTrue(store.owns(packTwo))
        fetcher.cutAfter = 800
        onMain { center.get("test:one") }
        center.await("test:one") { it is PackState.Failed }
        onMain { center.discard("test:one") }
        assertEquals(PackState.NotYet, center.stateOf("test:one"))
        assertEquals(PackState.Ready, center.stateOf("test:two"))
    }

    @Test
    fun anInstallThatRunsAtOnceOnTheCallersThreadStillEndsReadyAndKeepsItsLatestState() {
        // The queue starts inline, but disk work deliberately leaves the caller. Its eventual Ready state must survive worker completion.
        val inlineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val inline = DownloadCenter(listOf(packOne), PackInstaller(fetcher, store, files), store, inlineScope)
            inline.get("test:one")
            inline.await("test:one") { it == PackState.Ready }
            assertEquals(PackState.Ready, inline.stateOf("test:one"))
            assertTrue(store.isReady(packOne))
        } finally {
            runBlocking { inlineScope.coroutineContext[Job]!!.cancelAndJoin() }
        }
    }

    @Test
    fun packsAddedLaterAreKnownWithTheirTrueStateAndAddingTwiceChangesNothing() {
        val center = center()
        val later = testPack("later" to ByteArray(900) { (it * 7).toByte() }, id = "test:later")
        served["https://files.test/later"] = ByteArray(900) { (it * 7).toByte() }
        assertFailsWith<IllegalStateException> { center.stateOf("test:later") }

        onMain { center.add(listOf(later)) }
        assertEquals(PackState.NotYet, center.stateOf("test:later"))
        assertEquals(3, center.packs.size)
        onMain { center.add(listOf(later)) }
        assertEquals(3, center.packs.size)

        onMain { center.get("test:later") }
        center.await("test:later") { it == PackState.Ready }
        onMain { center.add(listOf(later)) }
        assertEquals(PackState.Ready, center.stateOf("test:later"))
        // A new center on the same disk sees the pack the moment it is added: the disk is the truth.
        val restarted = center()
        restarted.add(listOf(later))
        assertEquals(PackState.Ready, restarted.stateOf("test:later"))
    }

    /** Benefit 8/10: asking for a known pack before a lazy catalogue arrives must not erase that catalogue's saved request. */
    @Test
    fun lazyRegistrationKeepsUnregisteredSavedRequests() {
        store.saveQueue(listOf("test:later"))
        val center = center()
        onMain { center.get("test:one") }
        center.await("test:one") { it == PackState.Ready }
        val later = testPack("later" to byteArrayOf(1), id = "test:later")
        onMain { center.add(listOf(later)) }
        assertEquals(PackState.Paused(0), center.stateOf(later.id))
    }
}
