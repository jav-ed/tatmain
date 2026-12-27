package com.example.quran.core.download.kinds

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile

/**
 * The translations a reader can download: Tanzil's and QuranEnc's, one pack each. The lines are part of our list of translations
 * ([com.example.quran.core.translations.list.TranslationList]), written by `download_catalog.py` from our manifest and held against it by the build, one line per translation:
 * `translation|id|Language|Name|Translator|Last Update|bytes|url`. A line in another shape is broken data and stops the app.
 * The texts of QuranEnc.com stand before them, because each is the one we would take first in its language, as `quranenc|…` in the same shape, with their version in the place of the date and at the end how many explanations the text has.
 * There is no hash: the translation is its publisher's and may change without telling us, so the file is held by its size. A version the reader holds stays in use when
 * the list names a newer one: the newer one is an update, which the reader takes ([com.example.quran.core.updates]).
 */
object TranslationPacks {
    const val ID_PREFIX = "translation:"

    fun parse(catalog: String): List<DownloadPack> = catalog.lines().filter { it.isNotEmpty() }.map { line ->
        val fields = line.split('|')
        require(fields.size == FIELD_COUNTS[fields[0]]) { "A catalog line is not a translation entry: $line" }
        val id = fields[1]
        val fromQuranEnc = fields[0] == QURAN_ENC
        // The list can come from our address, so it may change what is current, but never where a translation comes from.
        val source = if (fromQuranEnc) QURAN_ENC_HOST else TANZIL_HOST
        require(fields[7].startsWith(source)) { "The translation $id comes from $source, not from ${fields[7]}" }
        DownloadPack(
            id = ID_PREFIX + id,
            kind = AssetKind.Translation,
            titleWords = { fields[3] },
            detailWords = { fields[2] },
            provider = if (fromQuranEnc) DataProvider.QuranEnc else DataProvider.Tanzil,
            license = if (fromQuranEnc) License.QuranEnc else License.TanzilTranslation,
            files = listOf(PackFile(url = fields[7], path = "${PATH_DIR}/$id.${if (fromQuranEnc) "csv" else "txt"}", sha256 = null, bytes = fields[6].toLong(), olderStays = true)),
            by = fields[4],
            version = fields[5],
        )
    }

    /** The number of explanations by the id of the text, from the same lines. Tanzil's have none. */
    fun explanations(lines: List<String>): Map<String, Int> =
        lines.map { it.split('|') }.filter { it[0] == QURAN_ENC }.associate { it[1] to it[8].toInt() }

    /** The translation id inside a pack id: `translation:en.sahih` gives `en.sahih`. */
    fun translationId(packId: String): String = packId.removePrefix(ID_PREFIX).also { require(packId.startsWith(ID_PREFIX)) { "$packId is not a translation pack" } }

    private const val TANZIL = "translation"
    private const val QURAN_ENC = "quranenc"
    private const val TANZIL_HOST = "https://tanzil.net/"
    private const val QURAN_ENC_HOST = "https://quranenc.com/"
    private val FIELD_COUNTS = mapOf(TANZIL to 8, QURAN_ENC to 9)
    private const val PATH_DIR = "Downloads/translations"
}
