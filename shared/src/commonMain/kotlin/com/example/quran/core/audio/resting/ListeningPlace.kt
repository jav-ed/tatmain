package com.example.quran.core.audio.resting

import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.spanOf
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.settings.parsePlace

/** The run of ayat that was played instead of a whole surah: some ayat of one surah, or with a [title] a page or a juz. */
data class ListeningRun(val first: AyahRef, val last: AyahRef, val title: String? = null)

/**
 * Where a recitation stopped: its ayah, and the [run] it belongs to when it was not a surah played whole. The reciter, what is heard and the repeats are not in it, they are the listener's
 * choices and live in the settings.
 */
data class ListeningPlace(val ayah: AyahRef, val run: ListeningRun? = null) {
    /** One line: the ayah, then the first and the last of the run, then its title, with tabs between them. */
    fun write(): String = listOfNotNull(ayah, run?.first, run?.last, run?.title).joinToString("\t")

    companion object {
        /** Reads what [write] wrote. Anything else is broken data and stops the load. */
        fun parse(line: String): ListeningPlace {
            val fields = line.split('\t')
            check(fields.size in setOf(1, 3, 4)) { "The saved place of the recitation is not an ayah, or an ayah with its run: '$line'" }
            return ListeningPlace(parsePlace(fields[0]), if (fields.size == 1) null else ListeningRun(parsePlace(fields[1]), parsePlace(fields[2]), fields.getOrNull(3)))
        }

        fun of(playing: PlayerState.Playing): ListeningPlace {
            val span = playing.span?.span
            val surah = playing.ayah.surah
            val run = when {
                span != null -> ListeningRun(AyahRef(span.parts.first().surah, span.parts.first().ayahs.first), AyahRef(span.parts.last().surah, span.parts.last().ayahs.last), span.title)
                playing.isRange -> ListeningRun(AyahRef(surah, playing.range.first), AyahRef(surah, playing.range.last))
                else -> null
            }
            return ListeningPlace(playing.ayah, run)
        }
    }
}

/** The recitation of [place] as the player shows it before anything of it is loaded, in the voice of [reciter]. */
fun QuranMetadata.resting(place: ListeningPlace, reciter: Reciter): PlayerState.Resting {
    check(contains(place.ayah)) { "The saved place of the recitation, ${place.ayah}, does not exist" }
    val surah = surah(place.ayah.surah)
    val run = place.run
    check(run == null || (contains(run.first) && contains(run.last) && place.ayah in run.first..run.last)) { "The saved run of the recitation, $run, does not hold ${place.ayah}" }
    val span = run?.title?.let { spanOf(it, run.first, run.last) }
    val range = when {
        span != null -> span.parts.first { it.surah == place.ayah.surah }.ayahs
        run != null -> run.first.ayah..run.last.ayah
        else -> null
    }
    return PlayerState.Resting(reciter, place.ayah, surah.ayahCount, surah.transliteratedName, range, span)
}
