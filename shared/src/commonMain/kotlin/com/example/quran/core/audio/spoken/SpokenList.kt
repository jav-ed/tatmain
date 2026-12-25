package com.example.quran.core.audio.spoken

import com.example.quran.core.audio.engine.AudioClip
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SURAH_COUNT

/**
 * Where one ayah of a reading is: a file of its own, or the part [clip] of the file of its surah. [path] is where that file lies in the app's folder once the listener has downloaded it,
 * and [onPhone] the whole path when it is there, so it is heard without the internet.
 */
data class SpokenPlace(val source: StreamSource, val clip: AudioClip?, val path: String, val onPhone: String? = null)

/**
 * The files of one [TranslationVoice], from `files/spoken/<id>.txt`, written by `Code/Development/Speech/Spoken_Translations/lists.py`.
 *
 * - A file per ayah: one line per surah in order, `<surah>|<bytes> <bytes> ...`, one size per ayah, 0 for a recording that is missing or breaks off.
 * - A file per surah: `<surah>|<first ayah>|<bytes>|<address>|<start>-<end> ...`, in milliseconds, one pair per ayah from the first on. The address is empty for the file at the voice's own address; a surah may
 *   have a second line with another file for ayat the first one lacks.
 *
 * Ayat a reading does not have are absent here, never filled from another voice.
 */
class SpokenList private constructor(private val places: Map<AyahRef, SpokenPlace>) {
    val sources: List<StreamSource> = places.values.map { it.source }.distinct()

    fun placeOf(ref: AyahRef): SpokenPlace? = places[ref]

    /** The places of the ayat [ayahs] of [surah] the reading has, in order. */
    fun placesOf(surah: Int, ayahs: IntRange): List<SpokenPlace> = ayahs.mapNotNull { places[AyahRef(surah, it)] }

    companion object {
        /** The folder of the downloaded readings, beside the `Audio` of the recitations. */
        private const val FOLDER = "Spoken"

        /** How much a whole reading is, from its list, without making a place for each ayah: for the page that lists every language. */
        fun bytesOf(voice: TranslationVoice, text: String): Long = text.lineSequence().filter { it.isNotEmpty() }.sumOf { line ->
            val fields = line.split('|')
            if (voice.shape is SpokenShape.PerSurah) fields[2].toLong() else fields[1].split(' ').sumOf(String::toLong)
        }

        private fun pathOf(voice: TranslationVoice, name: String) = "$FOLDER/${voice.id}/$name.mp3"

        private fun three(number: Int) = "$number".padStart(3, '0')

        fun parse(voice: TranslationVoice, text: String): SpokenList {
            val lines = text.lines().filter { it.isNotEmpty() }
            val places = when (val shape = voice.shape) {
                is SpokenShape.PerAyah -> ayahFiles(voice, shape, lines)
                is SpokenShape.PerSurah -> surahFiles(voice, shape, lines)
            }
            require(places.keys.map { it.surah }.distinct().size == SURAH_COUNT) { "The list of ${voice.id} does not hold every surah" }
            return SpokenList(places)
        }

        private fun ayahFiles(voice: TranslationVoice, shape: SpokenShape.PerAyah, lines: List<String>): Map<AyahRef, SpokenPlace> = buildMap {
            var number = 0
            lines.forEachIndexed { index, line ->
                val fields = line.split('|')
                require(fields.size == 2 && fields[0] == "${index + 1}") { "Line ${index + 1} of the list of ${voice.id} is not surah ${index + 1}: ${line.take(LINE_SHOWN)}" }
                fields[1].split(' ').forEachIndexed { at, bytes ->
                    number++
                    val ref = AyahRef(index + 1, at + 1)
                    if (bytes != ABSENT) put(ref, SpokenPlace(StreamSource(shape.of(ref, number), null, bytes.toLong()), null, pathOf(voice, three(ref.surah) + three(ref.ayah))))
                }
            }
            require(number == AYAHS_IN_THE_QURAN) { "The list of ${voice.id} has $number ayat, the Quran $AYAHS_IN_THE_QURAN" }
        }

        private fun surahFiles(voice: TranslationVoice, shape: SpokenShape.PerSurah, lines: List<String>): Map<AyahRef, SpokenPlace> = buildMap {
            val filesOf = mutableMapOf<Int, Int>()
            for (line in lines) {
                val fields = line.split('|')
                require(fields.size == SURAH_FIELDS) { "The list of ${voice.id} has a line that is not a file of a surah: ${line.take(LINE_SHOWN)}" }
                val surah = fields[0].toInt()
                val source = StreamSource(fields[3].ifEmpty { shape.address.replace("{surah}", fields[0].padStart(3, '0')) }, null, fields[2].toLong())
                // The file of a surah is named by it, a second one for ayat the first lacks by its place in the list too.
                val nth = (filesOf[surah] ?: 0) + 1
                filesOf[surah] = nth
                val path = pathOf(voice, if (nth == 1) three(surah) else "${three(surah)}_$nth")
                var before = 0L
                fields[4].split(' ').forEachIndexed { at, times ->
                    val ref = AyahRef(surah, fields[1].toInt() + at)
                    val (start, end) = times.split('-').map(String::toLong)
                    require(start >= before && end > start) { "The list of ${voice.id} has $ref from $start to $end after $before" }
                    before = end
                    require(put(ref, SpokenPlace(source, AudioClip(start, end), path)) == null) { "The list of ${voice.id} has $ref twice" }
                }
            }
        }

        private const val AYAHS_IN_THE_QURAN = 6236
        private const val ABSENT = "0"
        private const val SURAH_FIELDS = 5
        private const val LINE_SHOWN = 60
    }
}
