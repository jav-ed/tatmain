package com.example.quran.viewmodel

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.viewModelScope
import com.example.quran.core.app.AppState
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.core.settings.SettingsStore
import com.example.quran.testing.ReadingText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.Path
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Android can start the app over itself in one process: the restore of a backup does it, and the new start is made before the old one is gone. Both have their own queue over the same
 * folder. When both fetched, one moved the file the other was writing and the app stopped, on a new phone in its first minutes (seen in 0.17.0).
 */
class ReopenedDuringDownloadTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val opened = mutableListOf<AppViewModel>()

    @AfterTest
    fun cleanUp() {
        opened.forEach { it.viewModelScope.cancel() }
        files.deleteRecursively(root, mustExist = false)
    }

    /** The first transfer of the text runs until it is told to stop, and even then needs a moment to close its file, as a real connection does. */
    private inner class SlowToStop : FileFetcher {
        private val server = FakeFetcher(files, ReadingText.served())
        private val writing = ConcurrentHashMap.newKeySet<Path>()
        val begun = CompletableDeferred<Unit>()
        val writtenTwiceAtOnce: MutableSet<Path> = ConcurrentHashMap.newKeySet()

        override suspend fun fetch(request: FetchRequest): FetchResult {
            if (!writing.add(request.target)) writtenTwiceAtOnce.add(request.target)
            try {
                if (request.url in ReadingText.served() && begun.complete(Unit)) {
                    try { awaitCancellation() } finally { withContext(NonCancellable) { kotlinx.coroutines.delay(CLOSING_MILLIS) } }
                }
                return server.fetch(request)
            } finally {
                writing.remove(request.target)
            }
        }
    }

    @Test
    fun theNewStartWaitsUntilTheOldOneHasStoppedAndThenBringsTheText() = runBlocking {
        val settings = File.createTempFile("reopened", ".preferences_pb").apply { delete(); deleteOnExit() }
        val store = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { settings }))
        store.saveWelcomed()
        val server = SlowToStop()
        val support = DownloadSupport(root.toString(), server)
        fun open() = AppViewModel(store, createJvmPersonalData(), support).also(opened::add)

        withTimeout(TIMEOUT_MILLIS) {
            open()
            server.begun.await()
            // The old start is still alive here: Android takes it down only after the new one stands.
            open().state.first { it is AppState.Ready && it.text is QuranTextState.Available }
        }
        assertEquals(emptySet<Path>(), server.writtenTwiceAtOnce, "two starts of the app wrote the same file at once")
    }

    private companion object {
        const val CLOSING_MILLIS = 200L
        const val TIMEOUT_MILLIS = 30_000L
    }
}
