package com.example.quran.feature.reciters.faces

import com.example.quran.core.audio.Reciter

/** The voices in the order the page shows them: [here] have more on this phone than the short hearing, [others] are the rest. [here] is empty where the only such voice is the
 * one the reader came with: the stage shows it already, and a section with nothing else to choose would take a line of faces away. */
internal class VoiceOrder(val here: List<Reciter>, val others: List<Reciter>)

/**
 * The order is made once, when the page opens, and a tap on a face does not change it: the faces stay where the eye left them, and the voice the reader came with ([chosenId]) stays first, one
 * tap away. After it come the voices with a photograph, then those with a mark, each group in the order of the catalogue.
 */
internal fun voiceOrder(all: List<Reciter>, chosenId: String, surahsHere: (Reciter) -> Int, hasFace: (Reciter) -> Boolean): VoiceOrder {
    val sorted = all.sortedBy { if (it.id == chosenId) 0 else if (hasFace(it)) 1 else 2 }
    // One surah is what a hearing leaves behind; it is not yet a recitation the reader got.
    val (here, others) = sorted.partition { surahsHere(it) > 1 }
    return if (here.all { it.id == chosenId }) VoiceOrder(emptyList(), sorted) else VoiceOrder(here, others)
}

/** The voices whose name holds every word of [query], in any order. */
internal fun List<Reciter>.named(query: String): List<Reciter> {
    val words = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
    return filter { reciter -> words.all { reciter.name.contains(it, ignoreCase = true) } }
}
