package com.example.quran.core.audio.timing.qud

import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.audio.timing.SurahWords
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads `word_timestamps.json` of QUD's zip (schema 3, tier "word"): a row `[ref, start, end, canonical, silence, words]` for each recited span, with `words` a list of `[word, start, end]`.
 * Only the canonical rows are taken, the same rows the ayah times come from. The file is about 1.7 MB, so it is read by a small scanner of its own: a JSON tree of it would make some
 * 600,000 objects on the phone. Anything that is not the expected shape stops the read with the place it was found.
 */
object QudWordsParser {
    fun parse(voice: QudVoice, text: String): Map<Int, SurahWords> {
        val metaAt = text.indexOf("\"_meta\"")
        val rowsAt = text.indexOf("\"rows\"")
        if (metaAt < 0 || rowsAt < 0) throw BadTimesFile("The word times of ${voice.recitation} have no _meta or rows")
        val metaStart = text.indexOf('{', metaAt)
        val meta = Json.parseToJsonElement(text.substring(metaStart, text.indexOf('}', metaStart) + 1)).jsonObject
        for ((key, wanted) in listOf("slug" to voice.recitation, "schema_version" to "3", "units" to "ms", "riwayah" to "hafs", "tier" to "word")) {
            val found = meta[key]?.jsonPrimitive?.content
            if (found != wanted) throw BadTimesFile("The word times of ${voice.recitation} have $key $found instead of $wanted")
        }
        val scan = Scanner(text, text.indexOf('[', rowsAt))
        val bySurah = mutableMapOf<Int, Collected>()
        scan.expect('[')
        while (!scan.next(']')) {
            scan.expect('[')
            val ref = scan.string()
            scan.expect(','); scan.number()
            scan.expect(','); scan.number()
            scan.expect(','); val canonical = scan.boolean()
            scan.expect(','); scan.numberOrNull()
            scan.expect(','); scan.expect('[')
            val surah = ref.substringBefore(':').toIntOrNull() ?: scan.fail("a reference like 2:255, not $ref")
            val ayah = ref.substringAfter(':').toIntOrNull() ?: scan.fail("a reference like 2:255, not $ref")
            val into = if (canonical) bySurah.getOrPut(surah) { Collected() } else null
            while (!scan.next(']')) {
                scan.expect('[')
                val word = scan.number(); scan.expect(',')
                val start = scan.number(); scan.expect(',')
                val end = scan.number(); scan.expect(']')
                into?.add(ayah, word.toInt(), start.toInt(), end.toInt())
                scan.next(',')
            }
            scan.expect(']')
            scan.next(',')
        }
        return try {
            bySurah.mapValues { (_, collected) -> collected.words() }
        } catch (shape: IllegalArgumentException) {
            throw BadTimesFile("The word times of ${voice.recitation}: ${shape.message}")
        }
    }

    private class Collected {
        val starts = mutableListOf<Int>()
        val ends = mutableListOf<Int>()
        val ayahs = mutableListOf<Int>()
        val words = mutableListOf<Int>()

        fun add(ayah: Int, word: Int, start: Int, end: Int) {
            ayahs += ayah; words += word; starts += start; ends += end
        }

        fun words(): SurahWords {
            val counts = IntArray(ayahs.maxOrNull() ?: 0)
            ayahs.forEachIndexed { i, ayah -> counts[ayah - 1] = maxOf(counts[ayah - 1], words[i]) }
            return SurahWords(starts.toIntArray(), ends.toIntArray(), ayahs.toIntArray(), words.toIntArray(), counts)
        }
    }

    /** Reads the few kinds of value the rows hold, skipping white space; the first thing out of place stops it. */
    private class Scanner(private val text: String, private var at: Int) {
        fun fail(wanted: String): Nothing = throw BadTimesFile("QUD's word times: expected $wanted at character $at")

        private fun skip() { while (at < text.length && text[at].isWhitespace()) at++ }

        /** Takes [char] if it comes next. */
        fun next(char: Char): Boolean {
            skip()
            if (at < text.length && text[at] == char) { at++; return true }
            return false
        }

        fun expect(char: Char) { if (!next(char)) fail("'$char'") }

        fun string(): String {
            expect('"')
            val end = text.indexOf('"', at)
            if (end < 0) fail("the end of a text")
            return text.substring(at, end).also { at = end + 1 }
        }

        fun number(): Long {
            skip()
            val begin = at
            if (at < text.length && text[at] == '-') at++
            while (at < text.length && text[at].isDigit()) at++
            if (at == begin) fail("a number")
            return text.substring(begin, at).toLong()
        }

        fun numberOrNull(): Long? {
            skip()
            if (text.startsWith("null", at)) { at += 4; return null }
            return number()
        }

        fun boolean(): Boolean {
            skip()
            return when {
                text.startsWith("true", at) -> { at += 4; true }
                text.startsWith("false", at) -> { at += 5; false }
                else -> fail("true or false")
            }
        }
    }
}
