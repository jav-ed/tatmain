package com.example.quran.core.data

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.kinds.SurahRecitationPacks
import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.kinds.QuranTextCheck
import com.example.quran.core.download.kinds.ReadingPacks
import com.example.quran.core.download.model.StagedFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.model.text.ArabicFold
import com.example.quran.core.model.Quran
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.list.TranslationListFiles
import com.example.quran.core.translations.updates.TranslationVersion
import com.example.quran.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import com.example.quran.core.audio.spoken.SpokenList
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.download.kinds.SpokenPacks

/**
 * Loads the Quran files that the build imported into the app's resources (see Architecture/asset_Import.md).
 * The files are exactly the ones recorded in the checksum manifest, so reading them is the only import step.
 * A file that is missing or malformed throws: the app must not run on text it cannot trust.
 */
class QuranRepository(
    /** Where downloaded files are. Null where the platform cannot download: only what the build imported is then offered. */
    private val downloads: DownloadStore? = null,
) {
    private var catalog: List<DownloadPack>? = null
    private var translationList: TranslationList? = null

    /** The surah, juz and page tables: the part of the Quran data that ships with the app and holds no Quran text. */
    suspend fun loadMetadata(): QuranMetadata = withContext(Dispatchers.Default) {
        TanzilMetadataParser.parse(readText("$QURAN_DIR/quran-data.xml"))
    }

    /** The pack of the Quran text that the app installs by itself on the first start, from the list the build shipped (First run: Project_Manag/Docs/First_Run). */
    suspend fun readingPack(metadata: QuranMetadata): DownloadPack = ReadingPacks.parse(readText(READING_CATALOG), metadata)

    /**
     * The Arabic text in every script and the search text, read and checked against [metadata] (a surah with another number of ayat stops the app). The Madani text and the search text are the
     * installed [reading] pack, proven against its receipt as they are read: a file that changed on the phone stops the app and is removed, never shown. The verified Indo-Pak edition ships with its matching font.
     */
    suspend fun loadQuran(metadata: QuranMetadata, reading: DownloadPack): Quran = withContext(Dispatchers.Default) {
        val store = checkNotNull(downloads) { "The Quran text is installed through the downloads, and this platform has no way to download" }
        suspend fun installed(name: String) = store.readVerified(reading, ReadingPacks.fileOf(reading, name)).decodeToString(throwOnInvalidSequence = true)
        // The three files are read side by side: the app waits for this at every start, and none of them needs another.
        val arabic = async { TanzilTextParser.parse(installed(ReadingPacks.ARABIC_FILE)).passages }
        // The clean script is only for finding words: it is folded once here, and nothing of it is ever shown.
        val searchText = async { TanzilTextParser.parse(installed(ReadingPacks.SEARCH_FILE)).passages.map(ArabicFold::fold) }
        val indoPakSigns = async { KeyedTextParser.parse(readText("$QURAN_DIR/indopak-quranwbw.txt"), metadata) }
        Quran(metadata, arabic.await(), searchText.await(), indoPakSigns.await())
    }

    /** The translations bundled in this build, from the index the build writes (`file|Language|Name|version` per line). */
    suspend fun bundledTranslations(): List<TranslationChoice> =
        readText("$TRANSLATIONS_DIR/index.txt").lines().filter { it.isNotEmpty() }.map { line ->
            val parts = line.split('|')
            require(parts.size == 4) { "Translation index line is not file|Language|Name|version: $line" }
            TranslationChoice(id = parts[0].substringBeforeLast('.'), language = parts[1], name = parts[2], version = parts[3].ifEmpty { null })
        }

    /** The bundled translations and the ones the reader downloaded, which are on the phone and checked. */
    suspend fun translationChoices(): List<TranslationChoice> {
        val list = translationList()
        val bundled = bundledTranslations().map { it.copy(explanations = list.explanationsIn(it.id)) }
        val store = downloads ?: return bundled
        val own = downloadCatalog()
            .filter { pack -> pack.kind == AssetKind.Translation && TranslationPacks.translationId(pack.id) !in bundled.map { it.id } && store.isReady(pack) }
            .map { pack ->
                val id = TranslationPacks.translationId(pack.id)
                // QuranEnc wants the version named, and it is the one of the file on the phone, not the one of our list.
                val version = if (pack.provider == DataProvider.QuranEnc) TranslationVersion.held(store, pack) else null
                TranslationChoice(id, language = pack.detail, name = pack.title, version = version, explanations = list.explanationsIn(id))
            }
        return bundled + own
    }

    /**
     * A translation by its id, from the build's files or, when the reader downloaded it, from the phone: proven again against the hash of the
     * catalog before it is read, so a file that changed on the phone is never shown.
     */
    suspend fun loadTranslation(id: String): Translation = withContext(Dispatchers.Default) {
        val store = downloads
        val bundled = bundledTranslations().firstOrNull { it.id == id }
        val pack = if (store == null) null else downloadCatalog().firstOrNull { it.id == TranslationPacks.ID_PREFIX + id }
        val translation = if (pack != null && store != null && store.isReady(pack) && bundled == null) {
            val text = store.readVerified(pack, pack.files.single()).decodeToString(throwOnInvalidSequence = true)
            when (pack.provider) {
                DataProvider.QuranEnc -> QuranEncParser.parse(id, pack.title, text)
                DataProvider.Tanzil -> TranslationParser.parse(id, text)
                else -> error("No parser is known for the translation $id of ${pack.provider}")
            }
        } else if (bundled != null && bundled.fromQuranEnc) {
            QuranEncParser.parse(id, bundled.name, readText("$TRANSLATIONS_DIR/$id.csv"))
        } else {
            TranslationParser.parse(id, readText("$TRANSLATIONS_DIR/$id.txt"))
        }
        // By the version the text itself names, so a corrected one has none of the old notices.
        translation.withMistakes(translationList().mistakesIn(id, translation.info.edition))
    }

    /** Our list of the translations: what is current and which mistakes are known. The one the build shipped, or a newer one that has come since, read once. */
    suspend fun translationList(): TranslationList = translationList ?: readText(TRANSLATION_LIST).let { shipped -> downloads?.let { TranslationListFiles(it).newest(shipped) } ?: TranslationList.parse(shipped) }
        .also { translationList = it }

    /** What can be downloaded: the translations of our list and the catalogs the build shipped, one pack per line, read once. */
    suspend fun downloadCatalog(): List<DownloadPack> = catalog ?: (translationList().packs +
        com.example.quran.core.prayer.adhan.AdhanVoices.load().map { it.pack } +
        com.example.quran.core.audio.ReciterPictures.load(downloads).packs).also { catalog = it }

    /**
     * The recitations that can be downloaded: surahs and exact juz groups of each catalogued reciter, sharing the same verified file identities.
     * Thousands of lines, so it is read off the main thread and not with the first catalog.
     */
    suspend fun recitationPacks(metadata: QuranMetadata): List<DownloadPack> = withContext(Dispatchers.Default) {
        val text = readText(RECITATION_CATALOG)
        RecitationPacks.packsByReciter(text, metadata) { number -> "$number · ${metadata.surah(number).transliteratedName}" }.flatMap { (reciter, surahs) ->
            surahs + JuzPacks.packsOf(reciter, metadata, surahs)
        } + SurahRecitationPacks.load(metadata)
    }

    /** The surahs and juzs of one language that is read aloud. Its list is read only here, when somebody wants it: [SpokenPacks] says why. */
    suspend fun spokenPacks(voice: TranslationVoice, metadata: QuranMetadata): List<DownloadPack> = withContext(Dispatchers.Default) {
        SpokenPacks.packsOf(voice, SpokenList.parse(voice, readText("files/spoken/${voice.id}.txt")), metadata) { number -> "$number · ${metadata.surah(number).transliteratedName}" }
    }

    /** The packs of the languages of which something is on the phone, for the start of the app: the pages that count and remove downloads must know them. */
    suspend fun heldSpokenPacks(metadata: QuranMetadata): List<DownloadPack> = downloads?.let { store ->
        SpokenPacks.voicesIn(store.heldNames(), store.savedQueue()).flatMap { spokenPacks(it, metadata) }
    }.orEmpty()

    /** How much the whole reading of each language is, by the id of its voice. */
    suspend fun spokenSizes(): Map<String, Long> = withContext(Dispatchers.Default) { TranslationVoices.all.associate { it.id to SpokenList.bytesOf(it, readText("files/spoken/${it.id}.txt")) } }

    /**
     * Reads every text file of the app again and compares it with the fingerprint the build recorded (feature SD8). The bytes are
     * read from the app's own resources, the same ones the Quran was loaded from, so this checks what is really on the device.
     */
    suspend fun checkText(): TextCheck = withContext(Dispatchers.Default) {
        // The two Tanzil files that still ship are not the ones the reader is shown (those are downloaded), so a check of the shipped ones would prove nothing.
        val shipped = parseChecksums(readText("$QURAN_DIR/checksums.txt")).filterNot { (path, _) -> path == ReadingPacks.ARABIC_FILE || path == ReadingPacks.SEARCH_FILE }
        val files = shipped.map { (path, recorded) -> FileCheck(path, recorded, sha256Hex(Res.readBytes("$QURAN_DIR/$path"))) }
        TextCheck(checkArabic(), files)
    }

    // The installed text, read as the app reads it and held to the same final checks as on the day it arrived.
    private suspend fun checkArabic(): ArabicCheck {
        val metadata = loadMetadata()
        val reading = readingPack(metadata)
        val store = downloads?.takeIf { it.isReady(reading) } ?: return ArabicCheck.NotOnPhone
        return try {
            val staged = reading.files.map { StagedFile(it.path, store.readVerified(reading, it)) }
            QuranTextCheck(metadata).find(staged)?.let { found ->
                println("Arabic (Quran) did not pass the check: ${found.file}: ${found.fault.detail}")
                return ArabicCheck.Broken(found)
            }
            val arabic = staged.single { it.path == ReadingPacks.fileOf(reading, ReadingPacks.ARABIC_FILE).path }
            ArabicCheck.Whole(textVersion(arabic.bytes.decodeToString(throwOnInvalidSequence = true)))
        } catch (changed: DownloadFailure.ChangedAtSource) {
            // The store found a file that is not the one that arrived, and has removed it.
            println("Arabic (Quran) did not pass the check: ${changed.message}")
            ArabicCheck.Broken(FileFault(changed.fileName, TextFault.Changed()))
        }
    }

    // Decoding must fail on an invalid byte sequence, never replace it with a substitute character.
    private suspend fun readText(path: String): String =
        Res.readBytes(path).decodeToString(throwOnInvalidSequence = true)

    private companion object {
        const val QURAN_DIR = "files/quran"
        const val TRANSLATIONS_DIR = "$QURAN_DIR/translations"
        const val TRANSLATION_LIST = "files/downloads/translations.txt"
        const val RECITATION_CATALOG = "files/downloads/recitations.txt"
        const val READING_CATALOG = "files/downloads/reading.txt"
    }
}
