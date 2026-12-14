package com.example.quran.feature.downloads.controls

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.DownloadSettingsStore
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.FetchRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Policy and deletion are queue operations, including shared receipts and an installer that has not closed yet. */
class DownloadControlsTest {
    @Test
    fun unknownConnectionWaitsAndManualPauseDoesNotResumeWithWifi() = fixture { scope ->
        val network = MutableStateFlow(DownloadNetwork.Unknown)
        val prefs = preferences(scope)
        assertFalse(prefs.loadWifiOnly(), "Older installations keep the previous download behavior")
        prefs.saveWifiOnly(true)
        val policy = DownloadPolicy(prefs, network, scope).also { it.load() }
        val guarded = PackInstaller(PolicyFileFetcher(fetcher, policy), store)
        val center = DownloadCenter(listOf(one), guarded, store, scope, policy = policy)
        center.get(one.id)
        assertEquals(PackState.WaitingForWifi, center.stateOf(one.id))
        assertTrue(fetcher.requests.isEmpty())
        center.pause(one.id)
        network.value = DownloadNetwork.Wifi
        withTimeout(3000) { policy.state.first { it.network == DownloadNetwork.Wifi } }
        assertTrue(center.stateOf(one.id) is PackState.Paused)
        assertTrue(fetcher.requests.isEmpty(), "A connection change never undoes a manual Pause")
        center.get(one.id)
        withTimeout(3000) { center.states.first { it[one.id] == PackState.Ready } }
        assertEquals(1, fetcher.requests.size)
    }

    @Test
    fun losingWifiClosesTheActiveInstallerAndReturningWifiContinuesTheRequest() = fixture { scope ->
        val network = MutableStateFlow(DownloadNetwork.Wifi)
        val prefs = preferences(scope).also { it.saveWifiOnly(true) }
        val policy = DownloadPolicy(prefs, network, scope).also { it.load() }
        val started = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { if (!started.isCompleted) { started.complete(Unit); awaitCancellation() } }
        val guarded = PackInstaller(PolicyFileFetcher(fetcher, policy), store)
        val center = DownloadCenter(listOf(one), guarded, store, scope, policy = policy)
        center.get(one.id)
        withTimeout(3000) { started.await() }
        network.value = DownloadNetwork.Other
        withTimeout(3000) { center.states.first { it[one.id] == PackState.WaitingForWifi } }
        network.value = DownloadNetwork.Wifi
        withTimeout(3000) { center.states.first { it[one.id] == PackState.Ready } }
        assertEquals(2, fetcher.requests.size)
        assertTrue(store.owns(one))
    }

    @Test
    fun enablingWifiOnlyRebindsAnAlreadyRunningUnrestrictedRequest() = fixture { scope ->
        val network = MutableStateFlow(DownloadNetwork.Wifi)
        val policy = DownloadPolicy(preferences(scope), network, scope).also { it.load() }
        val started = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { if (!started.isCompleted) { started.complete(Unit); awaitCancellation() } }
        val guarded = PackInstaller(PolicyFileFetcher(fetcher, policy), store)
        val center = DownloadCenter(listOf(one), guarded, store, scope, policy = policy)
        center.get(one.id)
        withTimeout(3000) { started.await() }
        policy.chooseWifiOnly(true)
        withTimeout(3000) { center.states.first { it[one.id] == PackState.Ready } }
        assertEquals(listOf(false, true), fetcher.requests.map { it.requiresWifi })
    }

    @Test
    fun cachedOwnershipPassesANetworkHoldWithoutFetchingAnything() = fixture { scope ->
        installer.install(one) {}
        val network = MutableStateFlow(DownloadNetwork.Offline)
        val prefs = preferences(scope).also { it.saveWifiOnly(true) }
        val policy = DownloadPolicy(prefs, network, scope).also { it.load() }
        val guarded = PackInstaller(PolicyFileFetcher(fetcher, policy), store)
        val center = DownloadCenter(listOf(one, two, three), guarded, store, scope, policy = policy)
        center.get(three.id)
        assertEquals(PackState.WaitingForWifi, center.stateOf(three.id))
        center.get(two.id)
        withTimeout(3000) { center.states.first { it[two.id] == PackState.Ready } }
        assertTrue(store.owns(two))
        assertEquals(1, fetcher.requests.size, "Only the original fixture install used the transport")
        assertEquals(PackState.WaitingForWifi, center.stateOf(three.id))
    }

    @Test
    fun theTransferGuardReadsThePlatformValueBeforeTheUiCollectorCatchesUp() = fixture { scope ->
        val network = MutableStateFlow(DownloadNetwork.Wifi)
        val prefs = preferences(scope).also { it.saveWifiOnly(true) }
        val policy = DownloadPolicy(prefs, network, scope).also { it.load() }
        val guarded = PolicyFileFetcher(fetcher, policy)
        network.value = DownloadNetwork.Other
        assertFalse(policy.allowsTransfer)
        assertFailsWith<WifiRequired> {
            guarded.fetch(FetchRequest("https://files.test/private", root / "not-fetched", 3))
        }
        assertTrue(fetcher.requests.isEmpty())
    }

    @Test
    fun confirmationCannotRemoveANewlyProtectedPackOrExpandToANewRequest() = fixture { scope ->
        installer.install(one) {}
        val center = DownloadCenter(listOf(one, two), installer, store, scope)
        val owned = withTimeout(3000) { center.installed.first { it != null }!! }
        val plan = checkNotNull(center.removalPlan(owned))
        assertEquals(listOf(one.id), plan.packs.map { it.id })
        center.protect(mapOf(one.id to "Selected after opening"))
        assertFailsWith<IllegalStateException> { center.removeDownloads(plan) }
        assertTrue(store.owns(one))
        center.protect(emptyMap())
        installer.install(two) {}
        withTimeout(3000) { center.installed.first { it?.size == 2 } }
        center.removeDownloads(plan)
        withTimeout(3000) { center.removalState.first { it == null } }
        assertFalse(store.owns(one))
        assertTrue(store.owns(two))
    }

    @Test
    fun bulkRemovalKeepsProtectedAndBuiltInRequestsAndTheirSharedFiles() = fixture { scope ->
        installer.install(one) {}
        installer.install(two) {}
        installer.install(three) {}
        val builtIn = testPack("included" to byteArrayOf(7), id = "test:included")
        val center = DownloadCenter(listOf(one, two, three, builtIn), installer, store, scope, builtIn = setOf(builtIn.id))
        center.protect(mapOf(one.id to "Selected face"))
        assertEquals(setOf(two.id, three.id), center.removalPlan()!!.packs.map { it.id }.toSet())
        center.removeDownloads()
        assertEquals(setOf(two.id, three.id), center.removalState.value!!.ids)
        withTimeout(3000) { center.removalState.first { it == null } }
        assertTrue(store.owns(one))
        assertFalse(store.owns(two))
        assertFalse(store.owns(three))
        assertTrue(files.exists(store.pathOf(one.files.single())), "A protected request retains the shared bytes")
        assertFalse(files.exists(store.pathOf(three.files.single())))
        assertEquals(PackState.Ready, center.stateOf(builtIn.id))
    }

    @Test
    fun aFreshRequestDuringCleanupWaitsForWifiAndStillHonoursManualPause() {
        for (pauseAgain in listOf(false, true)) fixture { scope ->
            val deleting = CompletableDeferred<Unit>()
            val release = CountDownLatch(1)
            var marker: Path? = null
            val heldFiles = object : ForwardingFileSystem(files) {
                override fun delete(path: Path, mustExist: Boolean) {
                    if (path == marker) {
                        deleting.complete(Unit)
                        check(release.await(3, TimeUnit.SECONDS)) { "The cleanup fixture did not release its deletion barrier" }
                    }
                    super.delete(path, mustExist)
                }
            }
            val heldStore = DownloadStore(root, heldFiles)
            val original = PackInstaller(fetcher, heldStore)
            original.install(one) {}
            marker = heldStore.markerOf(one)
            val network = MutableStateFlow(DownloadNetwork.Offline)
            val prefs = preferences(scope).also { it.saveWifiOnly(true) }
            val policy = DownloadPolicy(prefs, network, scope).also { it.load() }
            val guarded = PackInstaller(PolicyFileFetcher(fetcher, policy), heldStore)
            val center = DownloadCenter(listOf(one), guarded, heldStore, scope, policy = policy)
            try {
                center.removeDownloads()
                withTimeout(3000) { deleting.await() }
                center.get(one.id)
                if (pauseAgain) center.pause(one.id)
            } finally { release.countDown() }
            withTimeout(3000) { center.removalState.first { it == null } }
            if (pauseAgain) assertEquals(PackState.Paused(0), center.stateOf(one.id))
            else assertEquals(PackState.WaitingForWifi, center.stateOf(one.id))
            assertEquals(listOf(one.id), heldStore.savedQueue())
            assertEquals(1, fetcher.requests.size, "Cleanup cannot turn the fresh request into an offline network call")
            network.value = DownloadNetwork.Wifi
            if (pauseAgain) {
                withTimeout(3000) { policy.state.first { it.network == DownloadNetwork.Wifi } }
                assertTrue(center.stateOf(one.id) is PackState.Paused)
                center.get(one.id)
            }
            withTimeout(3000) { center.states.first { it[one.id] == PackState.Ready } }
            assertEquals(2, fetcher.requests.size)
        }
    }

    @Test
    fun bulkRemovalCancelsAndJoinsAnActiveRequestBeforeDeletingItsClaim() = fixture { scope ->
        val started = CompletableDeferred<Unit>()
        fetcher.beforeAnswer = { started.complete(Unit); awaitCancellation() }
        val center = DownloadCenter(listOf(one), installer, store, scope)
        center.get(one.id)
        withTimeout(3000) { started.await() }
        center.removeDownloads()
        withTimeout(3000) { center.removalState.first { it == null } }
        assertFalse(store.hasClaim(one))
        assertFalse(store.owns(one))
        assertEquals(PackState.NotYet, center.stateOf(one.id))
        assertTrue(store.savedQueue().isEmpty())
    }

    private class Fixture {
        val files = FileSystem.SYSTEM
        val root = newTestRoot()
        val store = DownloadStore(root)
        private val bytes = ByteArray(4000) { it.toByte() }
        val one = testPack("shared" to bytes, id = "test:one")
        val two = testPack("shared" to bytes, id = "test:two")
        val three = testPack("private" to byteArrayOf(1, 2, 3), id = "test:three")
        val fetcher = FakeFetcher(files, mutableMapOf("https://files.test/shared" to bytes, "https://files.test/private" to byteArrayOf(1, 2, 3)))
        val installer = PackInstaller(fetcher, store)
        fun preferences(scope: CoroutineScope) = DownloadSettingsStore(PreferenceDataStoreFactory.create(scope = scope) { File(root.toString(), "policy.preferences_pb") })
    }

    private fun fixture(block: suspend Fixture.(CoroutineScope) -> Unit) = runBlocking {
        val fixture = Fixture()
        val scope = CoroutineScope(coroutineContext + SupervisorJob())
        try { fixture.block(scope) }
        finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
            fixture.files.deleteRecursively(fixture.root, mustExist = false)
        }
    }
}
