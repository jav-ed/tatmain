package com.example.quran.core.prayer.adhan.background

import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.model.StagedFile
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.sha256
import com.example.quran.core.download.transfer.DownloadFailure
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import org.jetbrains.compose.resources.decodeToImageBitmap

internal val hostedArt = File(System.getProperty("quran.assets.dir"), "Images/Adhan/Hosted/adhan/backgrounds")
internal val pictureList get() = hostedArt.resolve("manifest.json").readText()

class BackgroundCatalogueTest {
    @Test
    fun eachSceneHasTwoVerifiedDecodableFramesAndNoWebsitePosters() {
        val packs = BackgroundCatalogue.parse(pictureList)
        assertEquals(9, packs.size)
        assertEquals(BackgroundCatalogue.DEFAULT, packs.first().id)
        for (pack in packs) {
            val files = listOf(false, true).map { portrait ->
                val file = BackgroundCatalogue.frame(pack, portrait)
                val bytes = hostedArt.resolve(file.url.substringAfterLast('/')).readBytes()
                assertEquals(sha256(bytes), file.sha256)
                val image = bytes.decodeToImageBitmap()
                assertEquals(portrait, image.height > image.width)
                StagedFile(file.path, bytes)
            }
            checkNotNull(pack.check).verify(files)
        }
    }

    @Test
    fun badManifestAndFalseDimensionsStopBeforeInstallation() {
        for (bad in listOf(
            pictureList.replaceFirst("\"schema\": 1", "\"schema\": 0"),
            pictureList.replaceFirst("\"file\": \"", "\"file\": \"../"),
            pictureList.replaceFirst("\"width\": 1672", "\"width\": 32000"),
            pictureList.replaceFirst("\"dusk-portrait\"", "\"wrong-portrait\""),
        )) {
            assertFailsWith<IllegalArgumentException> { BackgroundCatalogue.parse(bad) }
        }
        val pack = BackgroundCatalogue.parse(pictureList).first()
        val files = pack.files.map { file ->
            val bytes = hostedArt.resolve(file.url.substringAfterLast('/')).readBytes()
            bytes[26] = 0
            StagedFile(file.path, bytes)
        }
        assertFailsWith<DownloadFailure.ChangedAtSource> { checkNotNull(pack.check).verify(files) }
    }

    @Test
    fun individualInstallationVerifiesHashesAndWorksOfflineUntilRemoved() = runBlocking {
        val root = newTestRoot()
        try {
            val pack = BackgroundCatalogue.parse(pictureList).first()
            val store = DownloadStore(root)
            val served = pack.files.associate { it.url to hostedArt.resolve(it.url.substringAfterLast('/')).readBytes() }.toMutableMap()
            val network = FakeFetcher(FileSystem.SYSTEM, served)
            val installer = PackInstaller(network, store)
            val portrait = BackgroundCatalogue.frame(pack, true)
            val original = served.getValue(portrait.url)
            served[portrait.url] = ByteArray(original.size)
            assertFailsWith<DownloadFailure.ChangedAtSource> { installer.install(pack) {} }
            assertFalse(store.owns(pack))
            served[portrait.url] = original
            installer.install(pack) {}
            assertTrue(network.requests.none { it.allowRedirects })
            served.clear()
            val restarted = DownloadStore(root)
            assertTrue(restarted.owns(pack))
            assertTrue(original.contentEquals(restarted.readVerified(pack, portrait)))
            restarted.remove(pack)
            assertFalse(restarted.owns(pack))
            assertTrue(pack.files.none { FileSystem.SYSTEM.exists(restarted.pathOf(it)) })
        } finally {
            FileSystem.SYSTEM.deleteRecursively(root)
        }
    }
}
