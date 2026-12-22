// ORIGIN: ours. The transliteration and the meaning are the app maker's own; the Arabic of each phrase is cut by script from the published text of the hadith the row names, never typed or changed by an agent.
// Rules: Project_Manag/Docs/Azan/Adhan/Words/linker_Words.md
package com.example.quran.core.prayer.adhan.words.ours

/** One phrase of the adhan: its id (allahu-akbar, hayya-salah, ...), the Arabic as cut from the hadith, our transliteration and our plain meaning. [draft] is a row the owner has not checked yet. */
class AdhanPhrase(val id: String, val arabic: String, val transliteration: String, val meaning: String, val draft: Boolean)

/** The phrases of the adhan, each once, in the order of the file (the order of the adhan; the repeats belong to each voice's times). */
class AdhanPhrases(val phrases: List<AdhanPhrase>) {
    private val byId = phrases.associateBy { it.id }

    fun of(id: String): AdhanPhrase = checkNotNull(byId[id]) { "The adhan has no phrase '$id'; the phrases are ${byId.keys.joinToString()}" }
}

/** When each phrase begins and ends in one voice, in milliseconds from the start of its file (not from its reviewed opening). [draft] is a voice whose times the owner has not heard yet. */
class VoiceTimes(val voiceId: String, val phrases: List<TimedPhrase>, val draft: Boolean) {
    init {
        require(phrases.isNotEmpty()) { "The adhan voice $voiceId has phrase times with no phrase in them" }
        phrases.zipWithNext().forEach { (a, b) -> require(b.startMs >= a.endMs) { "The phrase times of $voiceId overlap: ${a.id} ends at ${a.endMs} ms after ${b.id} begins at ${b.startMs} ms" } }
    }

    /**
     * The phrase being called at [fileMs]: the one that holds it, or, in a breath between two, the one just called, so the words do not blink out at every pause. Before the first phrase it is the first,
     * which is about to be called.
     */
    fun phraseAt(fileMs: Int): TimedPhrase = phrases[indexAt(fileMs)]

    /** The place of [phraseAt] in the order of the call, so the phrase before it and the one after it can stand around it. */
    fun indexAt(fileMs: Int): Int = phrases.indexOfLast { it.startMs <= fileMs }.coerceAtLeast(0)
}

class TimedPhrase(val id: String, val startMs: Int, val endMs: Int) {
    init {
        require(startMs in 0 until endMs) { "The phrase $id begins at $startMs ms and ends at $endMs ms: it must begin at 0 or later and end after it begins" }
    }
}
