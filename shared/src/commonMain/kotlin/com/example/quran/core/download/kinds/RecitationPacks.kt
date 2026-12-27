package com.example.quran.core.download.kinds

import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.model.QuranMetadata

/**
 * The recitations a reader can download: one pack per surah of a reciter, the ayah files of it as one install. The list is
 * `download_catalog_recitations.txt`, written by `recitation_catalog.py` from the audio manifest and shipped by the build after every line was held against
 * that manifest. A reciter is a header line `reciter|<id>|<folder>|<address with {n}>` followed by one line per ayah of the Quran,
 * `<SSSAAA>|<n>|<bytes>`, where n is the number of the ayah in the whole Quran, as the source counts it. A line in another shape, a reciter the
 * app does not know, a folder that is not the reciter's or a surah that does not have the ayat the metadata says is broken data and stops the app.
 * A line may carry a fourth field, the whole address of that one file: it is a file the source could not give and another provider did (none since
 * Al-Muaiqly moved to MP3Quran on 2026-12-02), and the pack that holds it says so ([DownloadPack.alsoFrom]).
 * There is no hash: the recordings are the providers', who may change them without telling us, so each file is held by its size.
 *
 * The files land in the folder the player reads (`Audio/<folder>/<SSSAAA>.mp3`), so a downloaded surah plays with nothing else to do.
 */
object RecitationPacks {
    const val ID_PREFIX = "recitation:"

    /** The id of the pack of [surah] of [reciterId]: `recitation:ar.husary:112`. */
    fun packId(reciterId: String, surah: Int): String = "$ID_PREFIX$reciterId:$surah"

    /** The reciter and the surah inside a pack id. */
    fun reciterAndSurah(packId: String): Pair<String, Int> {
        require(packId.startsWith(ID_PREFIX)) { "$packId is not a recitation pack" }
        val (reciterId, surah) = packId.removePrefix(ID_PREFIX).split(':').also { require(it.size == 2) { "$packId is not a recitation pack id" } }
        return reciterId to surah.toInt()
    }

    /** The ids of the reciters the list holds, in its order, read from the header lines only: cheap, for screens that only need to know who can be downloaded. */
    fun reciterIds(catalog: String): List<String> = catalog.lineSequence().filter { it.startsWith("reciter|") }.map { it.split('|')[1] }.filterNot(Reciters::isWithdrawn).toList()

    /**
     * The packs of one reciter, one per surah in the order of the Quran. [surahTitle] is how a surah is named in the lists. The whole [catalog] is read,
     * only the block of [reciter] is turned into packs.
     */
    fun packsOf(catalog: String, reciter: Reciter, metadata: QuranMetadata, surahTitle: (Int) -> String): List<DownloadPack> {
        val lines = catalog.lines()
        val start = lines.indexOfFirst { it.startsWith("reciter|${reciter.id}|") }
        require(start >= 0) { "The recitation list does not hold the reciter ${reciter.id}" }
        return packsAt(lines, start, reciter, metadata, surahTitle)
    }

    /** Parse all recording blocks from one line list, keeping the catalogue's reciter and pack order. */
    fun packsByReciter(catalog: String, metadata: QuranMetadata, surahTitle: (Int) -> String): List<Pair<Reciter, List<DownloadPack>>> {
        val lines = catalog.lines()
        // A voice that is not offered (Reciters.isWithdrawn) keeps its block in the list we hold, and is left out here and in reciterIds, so no page shows or downloads him.
        return lines.withIndex().filter { it.value.startsWith("reciter|") && !Reciters.isWithdrawn(it.value.split('|')[1]) }.map { (start, line) ->
            val reciter = Reciters.byId(line.split('|')[1])
            reciter to packsAt(lines, start, reciter, metadata, surahTitle)
        }
    }

    private fun packsAt(lines: List<String>, start: Int, reciter: Reciter, metadata: QuranMetadata, surahTitle: (Int) -> String): List<DownloadPack> {
        val header = lines[start].split('|')
        require(header.size == HEADER_FIELDS) { "A recitation list line is not a reciter header: ${lines[start]}" }
        require(header[2] == reciter.folder) { "The recitation list keeps ${reciter.id} in ${header[2]}, the app in ${reciter.folder}" }
        val address = header[3]
        require(address.startsWith("https://") && "{n}" in address) { "The address of ${reciter.id} is not https with {n}: $address" }

        var next = start + 1
        var leadIn: PackFile? = null
        return metadata.surahs.map { surah ->
            var alsoFrom: DataProvider? = null
            val files = (1..surah.ayahCount).map { ayah ->
                val line = lines.getOrNull(next++) ?: error("The recitation list ends before ${reciter.id} ${surah.number}:$ayah")
                val fields = line.split('|')
                require(fields.size == ROW_FIELDS || fields.size == ROW_FIELDS_WITH_ADDRESS) { "A recitation list line is not an ayah entry: $line" }
                val name = "${pad(surah.number)}${pad(ayah)}"
                require(fields[0] == name) { "${reciter.id}: expected $name, the list has ${fields[0]}" }
                val url = if (fields.size == ROW_FIELDS_WITH_ADDRESS) fields[3] else address.replace("{n}", fields[1])
                if (fields.size == ROW_FIELDS_WITH_ADDRESS) {
                    val other = providerOf(url, line)
                    require(alsoFrom == null || alsoFrom == other) { "${reciter.id} ${surah.number}: files from two other providers in one pack: $line" }
                    alsoFrom = other
                }
                PackFile(url = url, path = "$AUDIO_DIR/${reciter.folder}/$name.mp3", sha256 = null, bytes = fields[2].toLong())
            }
            if (surah.number == 1) leadIn = files.first()
            // Match PlaybackQueueBuilder: a whole surah needs the original 1:1 file before it, except surahs 1 and 9.
            // Shared ownership keeps that dependency when an overlapping juz or another surah is removed.
            val playable = if (surah.number != 1 && surah.number != 9) listOf(checkNotNull(leadIn) { "No lead-in recording before ${reciter.id} surah ${surah.number}" }) + files else files
            DownloadPack(
                id = packId(reciter.id, surah.number),
                kind = AssetKind.Recitation,
                titleWords = { surahTitle(surah.number) },
                detailWords = { reciter.name },
                provider = reciter.source.provider,
                license = License.Recitation,
                files = playable,
                by = reciter.name,
                thanked = listOf(reciter.source.provider.displayName, reciter.name),
                alsoFrom = alsoFrom,
            )
        }
    }

    /** The reciters of this build that have a list in the catalog, so the screens can say which ones can be downloaded. */
    fun downloadable(catalog: String): List<Reciter> = reciterIds(catalog).map { Reciters.byId(it) }

    /** The provider a file with its own address comes from, by the host of the address. An address of a host we do not thank is broken data. */
    private fun providerOf(url: String, line: String): DataProvider {
        val host = url.removePrefix("https://").substringBefore('/')
        return DataProvider.entries.firstOrNull { host == it.address || host.endsWith(".${it.address}") }
            ?: error("The recitation list names a file at $host, which is none of the providers the app thanks: $line")
    }

    private fun pad(number: Int) = number.toString().padStart(PAD, '0')

    private const val HEADER_FIELDS = 4
    private const val ROW_FIELDS = 3
    private const val ROW_FIELDS_WITH_ADDRESS = 4
    private const val PAD = 3
    private const val AUDIO_DIR = "Audio"
}
