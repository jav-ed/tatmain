package com.example.quran.core.download.kinds

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.juzSpan
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

/** Exact imported juz boundaries over the existing checked catalogue. A group references original files; it never copies or edits a recording. */
object JuzPacks {
    const val ID_PREFIX = "juz:"

    fun packId(reciterId: String, juz: Int): String = "$ID_PREFIX$reciterId:$juz"

    fun reciterAndJuz(id: String): Pair<String, Int> {
        require(id.startsWith(ID_PREFIX)) { "$id is not a juz download" }
        val parts = id.removePrefix(ID_PREFIX).split(':')
        require(parts.size == 2 && parts[0].isNotBlank()) { "Expected juz:<reciter>:<number>, got $id" }
        val juz = requireNotNull(parts[1].toIntOrNull()) { "Juz download has no numeric juz: $id" }
        require(juz in 1..30) { "Juz download is outside 1..30: $id" }
        return parts[0] to juz
    }

    fun packsOf(reciter: Reciter, metadata: QuranMetadata, surahs: List<DownloadPack>): List<DownloadPack> {
        require(reciter.shape == AudioShape.PerAyah) { "Exact juz downloads need ayah files: ${reciter.id} has ${reciter.shape}" }
        require(surahs.size == metadata.surahs.size) { "Juz downloads for ${reciter.id} need every surah; got ${surahs.size}" }
        val lead = surahs.single { it.id == RecitationPacks.packId(reciter.id, 1) }.files.first()
        val bySurah = metadata.surahs.associate { surah ->
            val pack = surahs.single { it.id == RecitationPacks.packId(reciter.id, surah.number) }
            val ownFiles = pack.files.filter { it.path.substringAfterLast('/').startsWith(surah.number.toString().padStart(3, '0')) }
            require(pack.kind == AssetKind.Recitation && pack.provider == reciter.source.provider && ownFiles.size == surah.ayahCount) {
                "Invalid surah catalogue for juz downloads: reciter=${reciter.id}, surah=${surah.number}, files=${pack.files.size}"
            }
            require(pack.files.filter { it !in ownFiles }.all { it.path == lead.path && it.sha256 == lead.sha256 && it.bytes == lead.bytes && it.url == lead.url }) {
                "Unexpected recording outside surah ${surah.number} in ${pack.id}; only the original lead-in may be shared"
            }
            ownFiles.forEachIndexed { index, file ->
                val expected = "Audio/${reciter.folder}/${reciter.fileName(AyahRef(surah.number, index + 1))}"
                require(file.path == expected) { "Juz file mapping mismatch: reciter=${reciter.id}, expected=$expected, actual=${file.path}" }
            }
            surah.number to ownFiles
        }
        return metadata.juzStarts.indices.map { index ->
            val juz = index + 1
            val span = metadata.juzSpan(juz)
            val selected = span.parts.flatMap { part -> part.ayahs.map { bySurah.getValue(part.surah)[it - 1] } }
            // The queue plays the original 1:1 recording before a new surah except 1 and 9. Keep it once, even if already in this juz.
            val needsLead = span.parts.any { it.ayahs.first == 1 && it.surah != 1 && it.surah != 9 }
            val files = (if (needsLead) listOf(bySurah.getValue(1).first()) + selected else selected).distinctBy { it.path }
            val otherProviders = surahs.mapNotNull { it.alsoFrom }.distinct().filter { provider ->
                files.any { file -> file.url.removePrefix("https://").substringBefore('/').let { host -> host == provider.address || host.endsWith(".${provider.address}") } }
            }
            require(otherProviders.size <= 1) { "Juz $juz of ${reciter.id} needs more secondary providers than the pack model supports: $otherProviders" }
            val first = surahs.first()
            DownloadPack(
                id = packId(reciter.id, juz), kind = AssetKind.Recitation, titleWords = { span.title },
                detailWords = { reciter.name + " · " + SharedPlacesText.ayatCount(span.ayahCount) }, provider = first.provider, license = first.license,
                files = files, by = reciter.name, thanked = first.thanked, alsoFrom = otherProviders.singleOrNull(),
            )
        }
    }
}
