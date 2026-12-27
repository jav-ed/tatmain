package com.example.quran.core.download.kinds

import com.example.quran.core.download.READING_NAME
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.language.words.DownloadsReadingText
import com.example.quran.core.model.QuranMetadata

/**
 * The Quran text the app reads, as one pack: the Arabic text and the text the search looks in, both Tanzil's plain files. The app does not carry them; it installs the pack
 * by itself on the first start (Project_Manag/Docs/First_Run). The list is `download_catalog_reading.txt`, written by `download_catalog.py` from the manifest (the address each
 * file was fetched from and its size) and shipped by the build after it was held against that manifest, one line per file: `reading|file name|bytes|url`.
 * There is no hash and the size is only a guess for the progress bar: Tanzil may change its text without telling us, so [QuranTextCheck] is the judge of what arrives.
 */
object ReadingPacks {
    const val ID = "reading:quran"
    const val ARABIC_FILE = "quran-uthmani.txt"
    const val SEARCH_FILE = "quran-simple-clean.txt"

    /** The pack, from the catalog. Any other shape is broken data and stops the app. */
    fun parse(catalog: String, metadata: QuranMetadata): DownloadPack {
        val lines = catalog.lines().filter { it.isNotEmpty() }
        require(lines.size == FILE_NAMES.size) { "The reading catalog has ${lines.size} lines, it needs one for each of $FILE_NAMES" }
        val files = lines.zip(FILE_NAMES).map { (line, name) ->
            val fields = line.split('|')
            require(fields.size == FIELD_COUNT && fields[0] == "reading" && fields[1] == name) { "A reading catalog line is not the entry for $name: $line" }
            PackFile(url = fields[3], path = "$PATH_DIR/$name", sha256 = null, bytes = fields[2].toLong(), sizeIsHint = true)
        }
        return DownloadPack(
            id = ID,
            kind = AssetKind.QuranText,
            titleWords = { READING_NAME },
            detailWords = { DownloadsReadingText.withSearch },
            provider = DataProvider.Tanzil,
            license = License.TanzilText,
            files = files,
            check = QuranTextCheck(metadata),
        )
    }

    /** The file of the pack that holds [name], [ARABIC_FILE] or [SEARCH_FILE]. */
    fun fileOf(pack: DownloadPack, name: String): PackFile = pack.files.single { it.path == "$PATH_DIR/$name" }

    private val FILE_NAMES = listOf(ARABIC_FILE, SEARCH_FILE)
    private const val FIELD_COUNT = 4
    private const val PATH_DIR = "Downloads/quran"
}
