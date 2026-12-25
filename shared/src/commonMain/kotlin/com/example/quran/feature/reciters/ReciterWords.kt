package com.example.quran.feature.reciters

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.Reciter
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.shortWords
import com.example.quran.core.download.model.InstallProgress

/*
 * What the pages of the reciters say, in the natural voice (Project_Manag/Docs/Brand/natural_Voice.md). Only what a source states or what was measured:
 * a source that does not name the recitation is told as it is, never filled in from memory.
 */

/** The recitation and style as the source names them, or what is known for sure: how the recording is cut. */
fun Reciter.styleLine(): String = details.recitation ?: when (shape) {
    AudioShape.PerAyah -> "Ayah by ayah"
    is AudioShape.PerSurah -> "One recording for each surah"
}

/** One line for a list: how the recording is named or cut. The quality is on the page of the reciter, where it can be said in full. */
fun Reciter.listLine(): String = styleLine()

/**
 * Whether the voice marks the ayah that is recited: a recording of one file per ayah always does, one per surah only where its times were checked. Where most surahs have no times the line says
 * where the ayah is marked and not where it is not: "marked as it is heard, except in 112 surahs" read as the opposite of the truth for the voices whose tables were refused for one row too many
 * (Project_Manag/Docs/Assets/Reciters/known_Issues.md, "A surah that plays whole").
 */
fun Reciter.followsAlongLine(): String = ayahLine() + if ((shape as? AudioShape.PerSurah)?.let { it.qud != null && it.withoutTimes.size < SURAHS } == true) " The word that is recited lights up too." else ""

// QUD's times hold every word as well (Project_Manag/Docs/Decisions/qud_Times.md), so a voice that takes them lights the recited word too; an ayah without word times keeps only its mark.
private fun Reciter.ayahLine(): String = when (val shape = shape) {
    AudioShape.PerAyah -> "The ayah that is recited is marked as it is heard."
    is AudioShape.PerSurah -> {
        val missing = shape.withoutTimes.size
        val timed = SURAHS - missing
        when {
            missing == SURAHS -> "Each surah plays as one continuous recording. Ayah follow-along is unavailable for this recording."
            missing == 0 -> "The ayah that is recited is marked as it is heard."
            missing > timed -> "The ayah that is recited is marked as it is heard in ${if (timed == 1) "one surah" else "$timed surahs"}; the others play as one continuous recording."
            missing == 1 -> "The ayah that is recited is marked as it is heard, except in one surah whose times do not fit its recording."
            else -> "The ayah that is recited is marked as it is heard, except in $missing surahs whose times do not fit their recording."
        }
    }
}

/** Whose times mark the ayah, named beside the voice they are for. Null where the recording's own provider publishes them, which the source line above already names. */
fun Reciter.timesLine(): String? = (shape as? AudioShape.PerSurah)?.qud?.let { "Ayah and word times by QUD Technologies" }

private const val SURAHS = 114 // the surahs of the Quran

/** Where a reciter stands on this phone, from the surahs that are here. The size is on the page of the voice, where it is got. [offered] is false for a recitation that is not offered for download. */
fun onPhoneLine(here: Int, total: Int, offered: Boolean): String = when {
    !offered -> "Not offered for download yet"
    here == total -> "The whole recitation is on this phone"
    here == 0 -> "Not on this phone"
    else -> "$here of $total surahs on this phone"
}

/** The recording-size/state line for surahs and juzs. The reciter is named above the list, so it is not repeated here. */
fun surahLine(pack: DownloadPack, state: PackState): String = when (state) {
    PackState.NotYet -> formatBytes(pack.bytes)
    PackState.Waiting -> "Waiting for its turn"
    PackState.WaitingForWifi -> "Waiting for Wi-Fi"
    is PackState.Working -> state.progress.shortWords()
    is PackState.Paused -> if (state.keptBytes > 0) "Paused, ${formatBytes(state.keptBytes)} kept" else "Waiting to continue"
    PackState.Ready -> "On this phone · ${formatBytes(pack.bytes)}"
    is PackState.Failed -> if (state.keptBytes > 0) "Stopped · ${formatBytes(state.keptBytes)} kept" else "Could not download · tap to try again"
}

/** What the whole recitation of a reciter, or the whole of a translation read aloud ([what]), is doing: the line of the row that gets it all. */
fun wholeLine(states: List<PackState>, packs: List<DownloadPack>, what: String = "recitation"): String {
    val running = states.count { it is PackState.Working || it == PackState.Waiting || it == PackState.WaitingForWifi }
    val done = states.count { it == PackState.Ready }
    return when {
        running > 0 -> "Getting the $what: $done of ${packs.size} surahs are here"
        done == packs.size -> "All ${packs.size} surahs are on this phone"
        else -> {
            val bytes = packs.indices.sumOf { if (states[it] == PackState.Ready) 0L else packs[it].bytes }
            "${packs.size - done} surahs to get · up to ${formatBytes(bytes)}"
        }
    }
}

/** The fraction of the bytes of all the surahs that are on the phone, for the line that grows while the whole recitation comes. */
fun wholeFraction(states: List<PackState>, packs: List<DownloadPack>): Float {
    val total = packs.sumOf { it.bytes }
    if (total == 0L) return 0f
    var have = 0L
    for (index in packs.indices) {
        have += when (val state = states[index]) {
            PackState.Ready -> packs[index].bytes
            is PackState.Working -> (state.progress as? InstallProgress.Fetching)?.done ?: 0L
            is PackState.Paused -> state.keptBytes
            else -> 0L
        }
    }
    return (have.toFloat() / total).coerceIn(0f, 1f)
}
