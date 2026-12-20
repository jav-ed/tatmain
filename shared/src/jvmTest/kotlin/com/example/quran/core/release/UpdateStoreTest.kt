package com.example.quran.core.release

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath

class UpdateStoreTest {
    private val file = File.createTempFile("news", ".preferences_pb").apply { delete(); deleteOnExit() }
    private val store = UpdateStore(PreferenceDataStoreFactory.create(produceFile = { file }))

    @Test
    fun onlyNewerPublishedVersionsAppearAndOnlyOnce() = runBlocking {
        assertNull(store.available("0.9.0", 10) { "0.8.9" })
        assertNull(store.available("0.9.0", 11) { "0.9.0" })
        assertEquals("0.10.0", store.available("0.9.0", 12) { "0.10.0" })
        store.markShown("0.10.0")
        assertNull(store.available("0.9.0", 12) { error("Repeated check on the same day") })
        assertNull(store.available("0.9.0", 13) { "0.10.0" })
        assertEquals("1.0.0", store.available("0.9.0", 14) { "1.0.0" })
        assertNull(store.available("1.0.0", 14) { error("Repeated check after install") })
    }

    @Test
    fun developmentInstallsSeeTheFinishedReleaseButNeverAPreviewTag() = runBlocking {
        val preview = "0.10.0-dev.18"
        assertNull(store.available(preview, 10) { "0.9.0" })
        assertEquals("0.10.0", store.available(preview, 11) { "0.10.0" })
        assertEquals("0.10.0", store.waiting("0.10.0-dev.19").first())
        assertNull(store.waiting("0.10.0").first())
        assertNull(store.waiting("0.10.1-dev.20").first())
        assertFailsWith<IllegalArgumentException> { store.waiting("0.10.0-dev.0") }
        assertFailsWith<IllegalArgumentException> { store.waiting("0.10.0-dev.18-extra") }
        assertFailsWith<IllegalArgumentException> {
            publishedVersion("""{"tag_name":"v0.10.0-dev.18","draft":false,"prerelease":false}""")
        }
        Unit
    }

    // The line in About the app must outlive "Not now" and leave once the app is updated.
    @Test
    fun aShownUpdateStillWaitsUntilItIsInstalled() = runBlocking {
        assertNull(store.waiting("0.9.0").first())
        assertEquals("0.10.0", store.available("0.9.0", 12) { "0.10.0" })
        store.markShown("0.10.0")
        assertEquals("0.10.0", store.waiting("0.9.0").first())
        assertNull(store.waiting("0.10.0").first())
    }

    @Test
    fun aDraftOrForeignTagCannotSupplyAnUpdate() {
        assertFailsWith<IllegalArgumentException> { publishedVersion("""{"tag_name":"v1.0.0","draft":true,"prerelease":false}""") }
        assertFailsWith<IllegalArgumentException> { publishedVersion("""{"tag_name":"v9.0.0","draft":false,"prerelease":true}""") }
        assertFailsWith<IllegalArgumentException> { publishedVersion("""{"tag_name":"v1.1.1/other","draft":false,"prerelease":false}""") }
    }

    @Test
    fun theRequestGoesToOneFixedAddressAndDiscardsTheResponseFile() = runBlocking {
        val folder = kotlin.io.path.createTempDirectory("release").toFile()
        val fetcher = object : FileFetcher {
            override suspend fun fetch(request: FetchRequest): FetchResult {
                assertEquals("https://api.github.com/repos/jav-ed/tatmain/releases/latest", request.url)
                assertEquals(false, request.allowRedirects)
                val response = """{"tag_name":"v1.0.0","draft":false,"prerelease":false,"body":"ignored"}"""
                FileSystem.SYSTEM.write(request.target) { writeUtf8(response) }
                return FetchResult(response.length.toLong(), false)
            }
        }
        try {
            assertEquals("1.0.0", latestRelease(fetcher, folder.path.toPath()))
            assertEquals(0, folder.listFiles()!!.size)
        } finally {
            folder.deleteRecursively()
        }
        Unit
    }
}
