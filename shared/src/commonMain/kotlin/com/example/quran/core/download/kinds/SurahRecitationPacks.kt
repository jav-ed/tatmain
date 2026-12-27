package com.example.quran.core.download.kinds

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.AudioSource
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.TimesSource
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.model.QuranMetadata

/**
 * Original surah MP3 and, only when verified for that exact recording, its untouched timing response. A row is
 * `surah|<n>|<audio bytes>|<audio address>|<timing bytes>|<timing address>`. There is no hash: the recordings are MP3Quran's, which may change them
 * without telling us, so each file is held by its size.
 */
object SurahRecitationPacks {
    /** Public catalogue reader for the app and development adapters; Compose's generated Res stays module-internal. */
    suspend fun load(metadata: QuranMetadata): List<DownloadPack> = parse(
        com.example.quran.resources.Res.readBytes("files/downloads/surah_recitations.txt").decodeToString(throwOnInvalidSequence = true), metadata,
    )

    fun parse(catalogue: String, metadata: QuranMetadata): List<DownloadPack> {
        val lines = catalogue.lineSequence().filter(String::isNotEmpty).toList()
        val packs = mutableListOf<DownloadPack>()
        val seen = mutableSetOf<String>()
        var at = 0
        while (at < lines.size) {
            val header = lines[at++].split('|')
            require(header.size == 3 && header[0] == "surah-reciter") { "Malformed surah recording header at line $at" }
            val reciter = Reciters.byId(header[1])
            require(seen.add(reciter.id)) { "Repeated surah recording block: ${reciter.id}" }
            require(reciter.source == AudioSource.MP3Quran && reciter.folder == header[2]) { "Surah recording source/folder differs: ${reciter.id}" }
            if (reciter.shape !is AudioShape.PerSurah) error("Surah catalogue names an ayah-file reciter: ${reciter.id}")
            for (surah in metadata.surahs) {
                val line = lines.getOrNull(at++) ?: error("Surah catalogue ends before ${reciter.id} surah ${surah.number}")
                val row = line.split('|')
                require(row.size == 6 && row[0] == "surah" && row[1].toIntOrNull() == surah.number) { "Expected ${reciter.id} surah ${surah.number} at line $at" }
                val name = reciter.surahFileName(surah.number)
                require(row[3].endsWith("/$name")) { "Surah audio URL names another file: ${reciter.id}, ${row[3]}" }
                val audio = checkedFile(row[3], "Audio/${reciter.folder}/$name", row[2])
                // A surah in withoutTimes has no table in its pack, and its catalogue line says so (0 bytes, no address). The build writes both from the same evidence (GenerateReciterCatalogue.kt) and the
                // check below refuses a line that disagrees with the voice, so the two cannot drift. Why a surah is without times: Project_Manag/Docs/Assets/Reciters/known_Issues.md.
                // A surah that takes QUD's times has none either: QUD's zip is the voice's, see QudTimesStore.
                val hasTimes = reciter.timesFrom(surah.number) == TimesSource.Published
                val files = if (hasTimes) {
                    require(row[5].startsWith("https://www.mp3quran.net/api/v3/ayat_timing?") && "surah=${surah.number}&" in row[5]) { "Timing URL names another surah: ${reciter.id}, ${row[5]}" }
                    listOf(audio, checkedFile(row[5], "Audio/${reciter.timesFolder}/${reciter.timesFileName(surah.number)}", row[4]))
                } else {
                    require(row[4] == "0" && row[5].isEmpty()) { "Rejected timing must not be downloadable: ${reciter.id}, surah=${surah.number}" }
                    listOf(audio)
                }
                packs += DownloadPack(
                    id = RecitationPacks.packId(reciter.id, surah.number), kind = AssetKind.Recitation,
                    titleWords = { "${surah.number} · ${surah.transliteratedName}" }, detailWords = { reciter.name },
                    provider = reciter.source.provider, license = License.MP3Quran, files = files,
                    by = reciter.name, thanked = listOf(reciter.source.provider.displayName, reciter.name),
                )
            }
        }
        require(packs.isNotEmpty()) { "The surah recording catalogue contains no complete recording" }
        return packs
    }

    private fun checkedFile(url: String, path: String, size: String): PackFile {
        val host = url.removePrefix("https://").substringBefore('/')
        require(host.endsWith(".mp3quran.net")) { "Untrusted surah file origin: $url" }
        val bytes = requireNotNull(size.toLongOrNull()) { "Surah file has no numeric byte count: $url, bytes=$size" }
        require(bytes > 0) { "Surah file needs a positive byte count: $url, bytes=$bytes" }
        return PackFile(url, path, null, bytes)
    }
}
