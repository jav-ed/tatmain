package com.example.quran.core.download.kinds

import com.example.quran.core.audio.PlaySpan
import com.example.quran.core.audio.juzSpan
import com.example.quran.core.audio.spoken.SpokenList
import com.example.quran.core.audio.spoken.SpokenPlace
import com.example.quran.core.audio.spoken.SpokenShape
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.QuranMetadata

/**
 * The readings of the translations as downloads (owner, 2026-12-25): a pack per surah of a voice, and one per juz where the voice has a file per ayah. A juz names the same files as its surahs, so nothing
 * is fetched or kept twice, as with the recitations ([JuzPacks]). An ayah the reading does not have is in no pack.
 *
 * All voices together are about 93,000 files, so the packs of a voice are made only when its page is opened or when something of it is on the phone ([voicesIn]), never all at the start.
 * There is no hash: the recordings are the providers', so each file is held by its size.
 */
object SpokenPacks {
    const val ID_PREFIX = "spoken:"
    const val JUZ_PREFIX = "spoken-juz:"

    fun packId(voiceId: String, surah: Int): String = "$ID_PREFIX$voiceId:$surah"
    fun juzPackId(voiceId: String, juz: Int): String = "$JUZ_PREFIX$voiceId:$juz"

    fun isJuz(packId: String): Boolean = packId.startsWith(JUZ_PREFIX)

    /** The voice of a pack, of a surah or of a juz. */
    fun voiceOf(packId: String): TranslationVoice {
        val fields = packId.split(':')
        require(fields.size == 3 && (packId.startsWith(ID_PREFIX) || isJuz(packId))) { "$packId is not a download of a translation that is read aloud" }
        return TranslationVoices.byId(fields[1])
    }

    /** The voices of which something is on the phone or was asked for, by the names the store keeps ([held]) and the ids that wait ([queued]). */
    fun voicesIn(held: Collection<String>, queued: Collection<String>): List<TranslationVoice> = TranslationVoices.all.filter { voice ->
        queued.any { it.startsWith("$ID_PREFIX${voice.id}:") || it.startsWith("$JUZ_PREFIX${voice.id}:") } ||
            held.any { it.startsWith("spoken_${voice.id}_") || it.startsWith("spoken-juz_${voice.id}_") }
    }

    fun packsOf(voice: TranslationVoice, list: SpokenList, metadata: QuranMetadata, surahTitle: (Int) -> String): List<DownloadPack> {
        val surahs = metadata.surahs.map { surah -> pack(voice, packId(voice.id, surah.number), { surahTitle(surah.number) }, { voice.languageName }, list.placesOf(surah.number, 1..surah.ayahCount)) }
        // A file per surah cannot be cut at a juz.
        if (voice.shape is SpokenShape.PerSurah) return surahs
        return surahs + metadata.juzStarts.indices.map { index ->
            val span: PlaySpan = metadata.juzSpan(index + 1)
            pack(voice, juzPackId(voice.id, index + 1), { span.title }, { voice.languageName + " · " + SharedPlacesText.ayatCount(span.ayahCount) }, span.parts.flatMap { list.placesOf(it.surah, it.ayahs) })
        }
    }

    private fun pack(voice: TranslationVoice, id: String, title: () -> String, detail: () -> String, places: List<SpokenPlace>): DownloadPack {
        require(places.isNotEmpty()) { "The reading ${voice.id} has no ayah for $id" }
        return DownloadPack(
            id = id, kind = AssetKind.SpokenTranslation, titleWords = title, detailWords = detail, provider = voice.provider, license = voice.provider.licenseOfReadings(),
            // The ayat of a surah in one file name it once.
            files = places.distinctBy { it.path }.map { PackFile(url = it.source.url, path = it.path, sha256 = it.source.sha256, bytes = it.source.bytes) },
            by = voice.title, thanked = listOfNotNull(voice.provider.displayName, voice.reader),
        )
    }

    private fun DataProvider.licenseOfReadings(): License = when (this) {
        DataProvider.QuranEnc -> License.QuranEnc
        DataProvider.IslamHouse -> License.IslamHouse
        DataProvider.IslamicNetwork -> License.Recitation
        else -> error("No terms are written down for a translation read aloud from $this. Read them first (Quran_Resources, External/Spoken_Translations/makers_And_Licences.md)")
    }
}
