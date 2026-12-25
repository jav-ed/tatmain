package com.example.quran.offscreen.standins

import com.example.quran.core.audio.ReciterPictures
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.audio.faces.ReciterFaces
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FetchResult
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.kinds.ReadingPacks
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.fonts.FontCatalog
import com.example.quran.core.translations.list.TranslationListFiles
import com.example.quran.core.download.transfer.KtorFileFetcher
import com.example.quran.core.prayer.adhan.words.ReviewTimings
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import java.net.URI
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.io.File
import java.nio.file.Files
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.kinds.SpokenPacks

/** The font catalogue the build checks (Quran_Resources, `Code/Fonts/catalog.txt`); the offscreen Gradle task passes its path. */
private fun fontCatalogText(): String =
    File(System.getProperty("quran.font.catalog") ?: error("The offscreen task needs the quran.font.catalog property")).readText()

/**
 * A server that is not one, for the offscreen pictures of the download flow. It serves our own copy of a Tanzil file, so the bytes are the ones the
 * catalog records and the check passes the way it does for a real download. [mode] says what the "network" does:
 * `instant` gives the whole file at once, `halfway` gives 45% of it and then waits for ever (a download caught in the middle), `offline` has no connection,
 * `changed` reports a verification failure without changing or reading any source text, and `interrupted` retains a synthetic non-text partial before losing connection.
 */
class ScriptedFetcher(private val assets: File, private val providerCopies: File, private val mode: String, private val audio: ScriptedAudio = ScriptedAudio(assets, providerCopies)) : FileFetcher {
    private val fontCatalog by lazy { fontCatalogText() }

    /** A translation is in the assets folder when the app ships it and in the provider copies when readers download it from Tanzil; never in both. */
    private fun translationFile(relative: String): File {
        val holders = listOf(assets, providerCopies).map { File(it, relative) }.filter { it.isFile }
        require(holders.size == 1) { "This offscreen fixture needs $relative in exactly one of $assets and $providerCopies, found in ${holders.size}." }
        return holders.single()
    }
    /** The held file of the Quran text that an address of the reading list names (Quran_Resources, `Code/download_catalog_reading.txt`). */
    private fun readingFile(url: String): File {
        val line = File(assets, "Code/download_catalog_reading.txt").readLines().filter { it.isNotEmpty() }.map { it.split('|') }.single { it[3] == url }
        return translationFile("Text/Tanzil/${line[1]}")
    }
    private val hosted by lazy {
        val client = HttpClient { followRedirects = false; install(HttpTimeout) { connectTimeoutMillis = 5_000; socketTimeoutMillis = 5_000 } }
        KtorFileFetcher(client = client).also { fetcher -> Runtime.getRuntime().addShutdownHook(Thread { fetcher.close() }) }
    }
    override suspend fun fetch(request: FetchRequest): FetchResult {
        if (mode == "hosted" && listOf("font_", "adhan_", "portraits_").any { request.target.parent?.name?.startsWith(it) == true }) {
            val uri = URI(request.url)
            require(uri.scheme == "https" && uri.host == "127.0.0.1" && uri.port in 1024..65535) { "A hosted font preview must use our loopback HTTPS service: ${request.url}" }
            return hosted.fetch(request).also { result -> println("Local HTTPS font response: host=${uri.host}, bytes=${result.bytes}/${request.expectedBytes}, resumed=${result.resumed}") }
        }
        if (mode == "offline") throw DownloadFailure.NoConnection()
        if (mode == "changed") throw DownloadFailure.ChangedAtSource(request.url.substringAfterLast('/'))
        if (mode == "interrupted") {
            // Only synthetic bytes, never a changed copy of Quran text or a translation.
            val partial = ByteArray(minOf(1024L, request.expectedBytes).toInt())
            request.onStart("\"scripted\"")
            FileSystem.SYSTEM.write(request.target) { write(partial) }
            request.onBytes(partial.size.toLong())
            throw DownloadFailure.NoConnection()
        }
        val parent = request.target.parent?.name.orEmpty()
        val bytes = when {
            parent.startsWith("portraits_") -> {
                val name = URI(request.url).path.substringAfterLast('/')
                File(assets, "Images/Reciters/Gallery/$name").readBytes()
            }
            parent.startsWith("adhan_aladhan-") -> {
                // Direct-provider samples never enter the hosted catalogue or make a network request in this fixture.
                val voice = AdhanVoices.load().singleOrNull { it.pack.provider == DataProvider.AlAdhan && it.pack.files.single().url == request.url }
                    ?: error("No active AlAdhan recording for ${request.url}")
                val sample = File(System.getProperty("quran.aladhan.samples"), "${voice.id}.mp3")
                check(sample.isFile && sample.length() == voice.pack.bytes) {
                    "Expected ${voice.pack.bytes} bytes for ${voice.id}. Prepare the samples with Code/Development/Assets/Adhan/aladhan.py."
                }
                sample.readBytes()
            }
            parent.startsWith("adhan_") -> {
                val catalog = File(System.getProperty("quran.catalog")).parentFile.resolve("Adhan/catalog.txt").readLines().map { it.split('|') }
                File(assets, catalog.single { request.url.endsWith("/${it[7]}") || request.url == it[6] }[3]).readBytes()
            }
            // The reciter faces and their list, which the app asks for at every start, from the tree Quran_Resources makes for our server (Code/Reciters/Pictures/Faces/faces.py).
            request.url.startsWith("${ReciterFaces.ORIGIN}/adhan/backgrounds/") ->
                File(assets, "Images/Adhan/Hosted" + URI(request.url).path).readBytes()
            // The paintings of the home, from the tree Quran_Resources makes for our server: a first start brings one by itself.
            request.url.startsWith("${ReciterFaces.ORIGIN}/landscapes/") -> File(assets, "Images/Landscapes/Hosted" + URI(request.url).path).readBytes()
            request.url.startsWith("${ReciterFaces.ORIGIN}/reciters/faces/") -> File(assets, "Images/Reciters/Faces/Hosted" + URI(request.url).path).readBytes()
            parent.startsWith("recitation_") || parent.startsWith("juz_") -> audio.bytes(request)
            // Never played offscreen, so nothing but the right number of bytes: no recording of a provider is copied into the fixture.
            parent.startsWith("spoken") -> ByteArray(request.expectedBytes.toInt())
            parent.startsWith("reading_") -> readingFile(request.url).readBytes()
            parent.startsWith("font_") -> {
                val fields = fontCatalog.lineSequence().filter { it.isNotEmpty() }.map { it.split('|') }
                    .single { it[5] == request.url || request.url.endsWith("/${it[6]}") }
                File(assets, fields[2]).readBytes()
            }
            // The list our address would give is the one the build ships, so a run has nothing newer unless `newerVersions:` laid one down.
            request.url == TranslationListFiles.URL -> File(System.getProperty("quran.translations.list") ?: error("The offscreen task needs the quran.translations.list property")).readBytes()
            request.url.startsWith(TANZIL_TRANSLATIONS) -> translationFile("Translations/Tanzil/${request.url.substringAfterLast('/')}.txt").readBytes()
            request.url.startsWith(QURAN_ENC_TRANSLATIONS) -> translationFile("Translations/QuranEnc/${request.url.substringAfterLast('/').substringBefore("_v")}.csv").readBytes()
            // No fallback: an address nobody taught the fixture stops the run and names itself, instead of looking like a missing translation file.
            else -> error("The offscreen fixture serves nothing for ${request.url}: give ScriptedFetcher.fetch a branch for it")
        }
        val end = if (mode == "halfway") bytes.size * HALF_PERCENT / 100 else bytes.size
        request.onStart("\"scripted\"")
        FileSystem.SYSTEM.write(request.target) { write(bytes, 0, end) }
        request.onBytes(end.toLong())
        if (end < bytes.size) awaitCancellation()
        return FetchResult(end.toLong(), resumed = false)
    }

    private companion object {
        const val HALF_PERCENT = 45
        const val TANZIL_TRANSLATIONS = "https://tanzil.net/trans/"
        const val QURAN_ENC_TRANSLATIONS = "https://quranenc.com/downloads/csv/"
    }
}

/** The downloads of an offscreen run: a disposable folder, scripted transport, and translation IDs or full audio pack IDs seeded through the installer. */
fun offscreenDownloads(mode: String, downloaded: List<String>, network: kotlinx.coroutines.flow.StateFlow<DownloadNetwork>? = null, readingText: Boolean = true, newerVersions: List<String> = emptyList()): DownloadSupport {
    val assets = File(System.getProperty("quran.assets.dir") ?: error("The offscreen task needs the quran.assets.dir property"))
    val providerCopies = File(System.getProperty("quran.providerCopies.dir") ?: error("The offscreen task needs the quran.providerCopies.dir property"))
    val catalog = File(System.getProperty("quran.catalog") ?: error("The offscreen task needs the quran.catalog property")).readText()
    val root = Files.createTempDirectory("offscreen-downloads").toFile()
    Runtime.getRuntime().addShutdownHook(Thread { root.deleteRecursively() })
    val audio = ScriptedAudio(assets, providerCopies)
    val store = DownloadStore(root.toOkioPath())
    // The app does not carry the Quran text: every run starts with it installed from the held files, through the real installer and its checks, unless the run is of the first start itself (`text: none`).
    if (readingText) installReadingText(store, assets, providerCopies, audio)
    if (downloaded.isNotEmpty()) {
        val installer = PackInstaller(ScriptedFetcher(assets, providerCopies, "instant", audio), store)
        val packs = TranslationPacks.parse(catalog).associateBy { it.id }
        val fonts = FontCatalog.parse(fontCatalogText()).associate { it.pack.id to it.pack }
        runBlocking {
            for (id in downloaded) {
                val pack = if (id.startsWith(RecitationPacks.ID_PREFIX) || id.startsWith(JuzPacks.ID_PREFIX)) audio.pack(id)
                    else if (id.startsWith("spoken")) QuranRepository().let { held -> held.spokenPacks(SpokenPacks.voiceOf(id), held.loadMetadata()).single { it.id == id } }
                    else if (id.startsWith(FontCatalog.ID_PREFIX)) fonts.getValue(id)
                    else if (id.startsWith("adhan:")) AdhanVoices.byId(id.removePrefix("adhan:")).pack
                    else if (id.startsWith("portraits:")) checkNotNull(ReciterPictures.load().packOf(id.removePrefix("portraits:")))
                    else packs.getValue(TranslationPacks.ID_PREFIX + id)
                installer.install(pack) {}
            }
        }
    }
    if (newerVersions.isNotEmpty()) layDownNewerList(store, newerVersions)
    // The pictures of the downloads center show the room facts: a phone with 18.3 GB free and a listening cache of 96 MB that "Clear" empties.
    var cacheBytes = 96_000_000L
    return DownloadSupport(
        root.absolutePath, ScriptedFetcher(assets, providerCopies, mode, audio), freeBytes = { 18_300_000_000L }, network = network,
        timingSource = { ReviewTimings(assets) },
        listeningCacheBytes = { cacheBytes }, clearListeningCache = { cacheBytes = 0L },
    )
}

/** A later release of our list, in which the translations [ids] have a newer version without a known mistake: how a corrected text looks to the app. Only the list is made up, no text, so the update itself does not arrive whole: the file is not as long as the list says. */
private fun layDownNewerList(store: DownloadStore, ids: List<String>) {
    val shipped = File(System.getProperty("quran.translations.list") ?: error("The offscreen task needs the quran.translations.list property")).readText()
    val listed = TranslationPacks.parse(shipped.lines().filter { it.startsWith("translation|") }.joinToString("\n")).map { TranslationPacks.translationId(it.id) }
    require(listed.containsAll(ids)) { "newerVersions names a translation the list does not have: $ids" }
    val newer = shipped.lines().joinToString("\n") { line ->
        val fields = line.split('|')
        when {
            fields[0] == "release" -> "release|999999"
            fields[0] == "translation" && fields[1] in ids -> fields.toMutableList().also { it[5] = "December 1, 2026"; it[6] = "${it[6].toLong() + 1}" }.joinToString("|")
            else -> line
        }
    }
    val target = store.root / DownloadStore.DOWNLOADS_DIR / "lists" / "translations_v2.txt"
    FileSystem.SYSTEM.createDirectories(checkNotNull(target.parent))
    FileSystem.SYSTEM.write(target) { writeUtf8(newer) }
}

/** The reading pack as the app builds it from the list we hold, for the preview of the loader. */
fun offscreenReadingPack(): DownloadPack {
    val assets = File(System.getProperty("quran.assets.dir") ?: error("The offscreen task needs the quran.assets.dir property"))
    val providerCopies = File(System.getProperty("quran.providerCopies.dir") ?: error("The offscreen task needs the quran.providerCopies.dir property"))
    val tables = listOf(assets, providerCopies).map { File(it, "Text/Tanzil/quran-data.xml") }.single { it.isFile }
    return ReadingPacks.parse(File(assets, "Code/download_catalog_reading.txt").readText(), TanzilMetadataParser.parse(tables.readBytes().decodeToString(throwOnInvalidSequence = true)))
}

/** Installs the Quran text of the reading list into [store] from the files we hold, the way the app does it on the first start but without a network (First run: Project_Manag/Docs/First_Run). */
private fun installReadingText(store: DownloadStore, assets: File, providerCopies: File, audio: ScriptedAudio) {
    val catalog = File(assets, "Code/download_catalog_reading.txt").readText()
    val fetcher = ScriptedFetcher(assets, providerCopies, "instant", audio)
    val tables = listOf(assets, providerCopies).map { File(it, "Text/Tanzil/quran-data.xml") }.single { it.isFile }
    val pack = ReadingPacks.parse(catalog, TanzilMetadataParser.parse(tables.readBytes().decodeToString(throwOnInvalidSequence = true)))
    runBlocking { PackInstaller(fetcher, store).install(pack) {} }
}

/** A store with the Quran text installed, for an offscreen run that has no downloads of its own (see [installReadingText]). */
fun offscreenReadingStore(): DownloadStore {
    val assets = File(System.getProperty("quran.assets.dir") ?: error("The offscreen task needs the quran.assets.dir property"))
    val providerCopies = File(System.getProperty("quran.providerCopies.dir") ?: error("The offscreen task needs the quran.providerCopies.dir property"))
    val root = Files.createTempDirectory("offscreen-reading").toFile()
    Runtime.getRuntime().addShutdownHook(Thread { root.deleteRecursively() })
    return DownloadStore(root.toOkioPath()).also { installReadingText(it, assets, providerCopies, ScriptedAudio(assets, providerCopies)) }
}
