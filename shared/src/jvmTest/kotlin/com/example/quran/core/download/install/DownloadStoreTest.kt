package com.example.quran.core.download.install

import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.testPack
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Benefit 9/10: equal-size changed catalogues must not appear ready, and an interrupted queue publication must retain the last complete request list. */
class DownloadStoreTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val store = DownloadStore(root)

    @AfterTest
    fun cleanUp() = files.deleteRecursively(root, mustExist = false)

    @Test
    fun readinessRequiresTheCurrentCatalogueEvenWhenSizesMatch() {
        val original = testPack("file.bin" to byteArrayOf(1, 2, 3))
        val changed = testPack("file.bin" to byteArrayOf(4, 5, 6))
        val path = store.pathOf(original.files.single())
        files.createDirectories(path.parent!!)
        files.write(path) { write(byteArrayOf(1, 2, 3)) }
        runBlocking { store.markReady(original) }
        assertTrue(store.isReady(original))
        assertFalse(store.isReady(changed))
    }

    @Test
    fun interruptionBeforeAtomicPublicationLeavesThePreviousQueueReadable() {
        store.saveQueue(listOf("test:first"))
        val interrupted = object : ForwardingFileSystem(files) {
            override fun atomicMove(source: Path, target: Path) {
                if (target.name == "queue.txt") throw IOException("Synthetic stop before queue publication")
                super.atomicMove(source, target)
            }
        }
        assertFailsWith<IOException> { DownloadStore(root, interrupted).saveQueue(listOf("test:second")) }
        assertEquals(listOf("test:first"), DownloadStore(root).savedQueue())
        assertTrue(files.exists(root / "Downloads/queue.txt.tmp"))
        store.saveQueue(listOf("test:second"))
        assertEquals(listOf("test:second"), store.savedQueue())
    }
}
