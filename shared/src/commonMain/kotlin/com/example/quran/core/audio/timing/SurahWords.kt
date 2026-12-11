package com.example.quran.core.audio.timing

/** The word of an ayah that sounds now: [word] counts the words of the ayah from 1, as the source numbers them, and the ayah has [words] of them. */
data class WordAt(val ayah: Int, val word: Int, val words: Int)

/**
 * When each word of one surah's recording sounds, in the order it is recited. A reciter who goes back and recites words again (after a pause, as reciters do) has
 * those words here again at their later times, so the list is in time order and a word number may come twice. An ayah that has no word times (one the source left
 * out, or one that was filled after a listen) has no entry and only its ayah is marked.
 *
 * A word is lit from its start until the next word starts, so a short breath between two words does not make the light blink; it goes out at the end of its ayah.
 */
class SurahWords(
    private val starts: IntArray,
    private val ends: IntArray,
    private val ayahs: IntArray,
    private val words: IntArray,
    /** For each ayah of the surah (index 0 is ayah 1) the number of words the source counts in it, 0 where it has no word times. */
    private val counts: IntArray,
) {
    init {
        require(starts.size == ends.size && starts.size == ayahs.size && starts.size == words.size) { "Word times need a start, an end, an ayah and a word number for every word" }
        for (i in starts.indices) {
            require(starts[i] >= 0 && ends[i] >= starts[i]) { "Word ${words[i]} of ayah ${ayahs[i]} ends at ${ends[i]} ms before it starts at ${starts[i]} ms" }
            require(i == 0 || starts[i] >= starts[i - 1]) { "Word ${words[i]} of ayah ${ayahs[i]} starts at ${starts[i]} ms, before the word recited before it" }
            require(ayahs[i] in 1..counts.size && words[i] in 1..counts[ayahs[i] - 1]) { "Word ${words[i]} of ayah ${ayahs[i]} is outside the words the surah counts" }
        }
    }

    // Two reads of the same file are the same times: the times of a surah are compared by what they hold (AyahTimes is a data class).
    override fun equals(other: Any?): Boolean = other is SurahWords && starts.contentEquals(other.starts) && ends.contentEquals(other.ends) &&
        ayahs.contentEquals(other.ayahs) && words.contentEquals(other.words) && counts.contentEquals(other.counts)

    override fun hashCode(): Int = starts.contentHashCode() * 31 + ayahs.contentHashCode()

    /** How many words the source counts in [ayah], or 0 when it has no word times for it. */
    fun countIn(ayah: Int): Int = counts.getOrElse(ayah - 1) { 0 }

    /** The word that sounds at [positionMillis], or null before the first word, between ayat and after the last word of an ayah. */
    fun at(positionMillis: Long): WordAt? {
        var low = 0
        var high = starts.size - 1
        var found = -1
        while (low <= high) {
            val middle = (low + high) / 2
            if (starts[middle] <= positionMillis) {
                found = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        if (found < 0) return null
        val next = found + 1
        val sameAyahNext = next < starts.size && ayahs[next] == ayahs[found]
        // Lit until the next word of the same ayah starts; the last word of an ayah only until its own end.
        val lastsUntil = if (sameAyahNext) starts[next] else ends[found]
        if (positionMillis >= lastsUntil) return null
        return WordAt(ayahs[found], words[found], counts[ayahs[found] - 1])
    }
}
