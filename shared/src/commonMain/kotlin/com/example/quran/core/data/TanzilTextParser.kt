package com.example.quran.core.data

import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.SURAH_COUNT

/** The ayah text of one Tanzil file, and the comment block at its end (license notice or translation details). */
class TanzilFile(val passages: Passages, val footer: List<String>)

/**
 * Reads a Tanzil text file: one line per ayah in the form `sura|aya|text`, then an optional footer of blank
 * lines and `#` comment lines. The text after the second bar is taken exactly as it is. It is never trimmed,
 * normalized or re-encoded, because the Quran text must never change.
 *
 * The file must be well formed. Anything unexpected (a carriage return, a missing or repeated ayah, a line
 * that is neither data nor footer) stops with a [TanzilShapeException], since guessing could alter or lose text.
 */
object TanzilTextParser {
    fun parse(content: String): TanzilFile {
        if ('\r' in content) badLine("Tanzil file contains a carriage return, it must use plain line feeds")

        val bySurah = List(SURAH_COUNT) { mutableListOf<String>() }
        val footer = mutableListOf<String>()
        var inFooter = false
        var lastSurah = 0
        var lastAyah = 0

        for ((index, line) in content.split('\n').withIndex()) {
            val lineNumber = index + 1
            // The footer starts with the first blank or comment line, and from then on only those may follow.
            if (line.isEmpty() || line.startsWith("#")) {
                inFooter = true
                footer += line
                continue
            }
            if (inFooter) badLine("Line $lineNumber: ayah text after the footer started")

            val firstBar = line.indexOf('|')
            val secondBar = line.indexOf('|', firstBar + 1)
            if (firstBar <= 0 || secondBar <= firstBar + 1) badLine("Line $lineNumber is not in the form sura|aya|text")
            val surah = line.substring(0, firstBar).toIntOrNull()
            val ayah = line.substring(firstBar + 1, secondBar).toIntOrNull()
            if (surah == null || ayah == null) badLine("Line $lineNumber has a sura or aya that is not a number")
            if (surah !in 1..SURAH_COUNT) badLine("Line $lineNumber: surah $surah is outside 1..$SURAH_COUNT")
            val text = line.substring(secondBar + 1)
            if (text.isEmpty()) throw TanzilShapeException(TextFault.EmptyAyah(surah, ayah, "Line $lineNumber ($surah:$ayah) has no text"))

            // Ayat must arrive in order: the next ayah of the same surah, or ayah 1 of the next surah.
            val inOrder = (surah == lastSurah && ayah == lastAyah + 1) || (surah == lastSurah + 1 && ayah == 1)
            if (!inOrder) throw TanzilShapeException(TextFault.OutOfOrder(lastSurah, lastAyah, "Line $lineNumber: $surah:$ayah follows $lastSurah:$lastAyah"))

            bySurah[surah - 1] += text
            lastSurah = surah
            lastAyah = ayah
        }
        return TanzilFile(Passages(bySurah), footer)
    }

    private fun badLine(detail: String): Nothing = throw TanzilShapeException(TextFault.BadLine(detail))
}
