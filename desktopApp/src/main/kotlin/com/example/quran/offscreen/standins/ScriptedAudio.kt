package com.example.quran.offscreen.standins

import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.AudioShape
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.kinds.SurahRecitationPacks
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.transfer.FetchRequest
import java.io.File

/** Local fixture transport only. Reads the exact held originals, with the normal installer checking their catalogue sizes. No network. */
class ScriptedAudio(private val assets: File, private val providerCopies: File) {
    private val catalog by lazy { File(System.getProperty("quran.recitation.catalog") ?: error("Offscreen audio needs quran.recitation.catalog")).readText() }
    private val metadata by lazy { TanzilMetadataParser.parse(File(assets, "Text/Tanzil/quran-data.xml").readText()) }
    private val packs = mutableMapOf<String, List<DownloadPack>>()

    private fun of(reciterId: String): List<DownloadPack> = packs.getOrPut(reciterId) {
        val reciter = Reciters.byId(reciterId)
        if (reciter.shape is AudioShape.PerSurah) return@getOrPut kotlinx.coroutines.runBlocking {
            SurahRecitationPacks.load(metadata).filter { it.id.startsWith("recitation:$reciterId:") }
        }
        val surahs = RecitationPacks.packsOf(catalog, reciter, metadata) { "Surah $it" }
        surahs + JuzPacks.packsOf(reciter, metadata, surahs)
    }

    fun pack(id: String): DownloadPack {
        val reciterId = when {
            id.startsWith(JuzPacks.ID_PREFIX) -> JuzPacks.reciterAndJuz(id).first
            else -> RecitationPacks.reciterAndSurah(id).first
        }
        return of(reciterId).single { it.id == id }
    }

    fun bytes(request: FetchRequest): ByteArray {
        val owner = checkNotNull(request.target.parent) { "Scripted audio has no staging owner: ${request.target}" }.name
        val reciter = Reciters.all.singleOrNull { owner.startsWith("recitation_${it.id}_") || owner.startsWith("juz_${it.id}_") }
            ?: error("No audio owner matches staging folder $owner for ${request.url}")
        val file = of(reciter.id).asSequence().flatMap { it.files.asSequence() }.firstOrNull { it.url == request.url }
            ?: error("No verified audio catalogue entry for ${request.url}, owner=$owner")
        // The originals are grouped by source; the installed layout omits that source folder because the player selects a reciter.
        val relative = if (reciter.shape is AudioShape.PerSurah) "Audio/MP3Quran/${file.path.removePrefix("Audio/")}" else "Audio/AlQuranCloud/${reciter.folder}/${file.path.substringAfterLast('/')}"
        val original = File(providerCopies, relative)
        require(original.isFile) { "This offscreen fixture requires a held original: $relative. Remote verification does not retain audio files." }
        return original.readBytes()
    }
}
