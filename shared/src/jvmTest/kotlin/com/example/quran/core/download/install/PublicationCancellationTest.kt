package com.example.quran.core.download.install

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import com.example.quran.core.download.model.PackState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Benefit 9/10: pause/discard meeting publication and app closure must not leave a hidden ready pack or revive a discarded request. */
class PublicationCancellationTest {
    @Test
    fun aPauseAfterPublicationReconcilesToReady() = exercise(discard = false)

    @Test
    fun aDiscardAfterPublicationRemovesReadyDataBeforeScopeClosureCompletes() = exercise(discard = true)

    private fun exercise(discard: Boolean) = runBlocking {
        val root = newTestRoot()
        val published = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        val parent = SupervisorJob()
        val scope = CoroutineScope(parent + Dispatchers.Default)
        val files = object : ForwardingFileSystem(FileSystem.SYSTEM) {
            override fun atomicMove(source: Path, target: Path) {
                super.atomicMove(source, target)
                if (target.name.endsWith(".ok")) {
                    published.complete(Unit)
                    check(release.await(5, TimeUnit.SECONDS)) { "Synthetic publication gate was not released" }
                }
            }
        }
        val bytes = byteArrayOf(1, 2, 3)
        val pack = testPack("file.bin" to bytes)
        val store = DownloadStore(root, files)
        val fetcher = FakeFetcher(files, mutableMapOf("https://files.test/file.bin" to bytes))
        val center = DownloadCenter(listOf(pack), PackInstaller(fetcher, store, files), store, scope)
        try {
            center.get(pack.id)
            withTimeout(5_000) { published.await() }
            if (discard) center.discard(pack.id) else center.pause(pack.id)
            release.countDown()
            parent.cancelAndJoin()
            if (discard) {
                assertEquals(PackState.NotYet, center.stateOf(pack.id))
                assertFalse(store.isReady(pack))
                assertFalse(files.exists(store.pathOf(pack.files.single())))
            } else {
                assertEquals(PackState.Ready, center.stateOf(pack.id))
                assertTrue(store.isReady(pack))
            }
            assertTrue(store.savedQueue().isEmpty())
        } finally {
            release.countDown()
            parent.cancelAndJoin()
            FileSystem.SYSTEM.deleteRecursively(root, mustExist = false)
        }
    }
}
