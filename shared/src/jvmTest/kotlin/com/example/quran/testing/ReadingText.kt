package com.example.quran.testing

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.kinds.ReadingPacks
import com.example.quran.core.download.model.DownloadPack
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.nio.file.Files

/**
 * The Quran text of the tests (First run: Project_Manag/Docs/First_Run). The app no longer carries it, so a test installs the reading pack first, from the held real files, through the real
 * installer and its final checks: the same pack the app asks for, the addresses of its catalog, the bytes of the files we hold, no network and no invented text.
 */
object ReadingText {
    private val catalog = AssetFiles.text("Code/download_catalog_reading.txt")
    private val held: Map<String, java.io.File> = catalog.lines().filter { it.isNotEmpty() }.associate { line ->
        val fields = line.split('|')
        fields[3] to AssetFiles.file("Text/Tanzil/${fields[1]}")
    }

    val pack: DownloadPack = ReadingPacks.parse(catalog, TanzilMetadataParser.parse(AssetFiles.text("Text/Tanzil/quran-data.xml")))

    /** Installs the pack into [store] if it is not there yet. */
    fun install(store: DownloadStore) {
        if (store.isReady(pack)) return
        runBlocking { PackInstaller(HeldFilesFetcher(held), store).install(pack) {} }
    }

    /** One store with the text installed, made once for the whole run of this JVM and only ever read: a test that changes what is installed makes a store of its own. */
    val shared: DownloadStore by lazy {
        val root = Files.createTempDirectory("quran-reading-text").toOkioPath()
        Runtime.getRuntime().addShutdownHook(Thread { FileSystem.SYSTEM.deleteRecursively(root, mustExist = false) })
        DownloadStore(root).also(::install)
    }

    /** An empty store, for a test of the first run itself. */
    fun empty(): DownloadStore = DownloadStore(Files.createTempDirectory("quran-empty-text").toOkioPath())

    /** The held files by address as bytes, for a server in memory ([com.example.quran.core.download.FakeFetcher]) that a test holds back or makes fail. */
    fun served(): MutableMap<String, ByteArray> = held.mapValues { it.value.readBytes() }.toMutableMap()

    /** The held files by address, for a test that brings its own fetcher or wraps this one. */
    fun fetcher(): HeldFilesFetcher = HeldFilesFetcher(held)
}
