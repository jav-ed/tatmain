package com.example.quran.core.data

import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.QuranMetadata

/**
 * Reads the text of QuranWBW.com in its "ayah by ayah, with ayah" form (feature R18): one line per ayah in the order of the Quran, `surah:ayah`, a tab and the text, every line closed by CR LF.
 * The text of each ayah is everything between the tab and the end of the line, exactly as the file has it, never trimmed, normalized or re-encoded, because the Quran text must never change.
 *
 * Every place is checked against the structure data ([metadata]). Anything unexpected stops the app with an error that names the ayah, never prints its text: a guess could alter or lose text.
 */
object KeyedTextParser {
    fun parse(content: String, metadata: QuranMetadata): Passages {
        require(content.endsWith(LINE_END)) { "The text does not close its last line" }
        val lines = content.removeSuffix(LINE_END).split(LINE_END)
        val expected = metadata.surahs.sumOf { it.ayahCount }
        require(lines.size == expected) { "The text has ${lines.size} ayat, the structure data has $expected" }

        var index = 0
        val bySurah = metadata.surahs.map { surah ->
            List(surah.ayahCount) { ayah ->
                val line = lines[index++]
                val key = "${surah.number}:${ayah + 1}\t"
                require(line.startsWith(key)) { "Line $index is not ayah ${key.trimEnd()}" }
                val text = line.substring(key.length)
                require(text.isNotEmpty()) { "Ayah ${key.trimEnd()} has an empty text" }
                require(text.none { it == '\t' || it == '\r' || it == '\n' }) { "Ayah ${key.trimEnd()} holds a tab or a line break" }
                text
            }
        }
        return Passages(bySurah)
    }

    private const val LINE_END = "\r\n"
}
