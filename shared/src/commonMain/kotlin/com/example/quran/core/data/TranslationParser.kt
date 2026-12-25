package com.example.quran.core.data

import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationInfo

/**
 * Turns the content of a Tanzil translation file into a [Translation]. The ayah lines are read like the
 * Arabic text (see [TanzilTextParser]). The footer carries the details in lines such as `#  Translator: ...`.
 * Every detail must be there: an unnamed translation could not be credited.
 */
object TranslationParser {
    fun parse(id: String, content: String): Translation {
        val file = TanzilTextParser.parse(content)
        val details = file.footer
            .mapNotNull { line -> DETAIL_LINE.matchEntire(line) }
            .associate { match -> match.groupValues[1] to match.groupValues[2] }

        fun detail(key: String) = details[key] ?: error("Translation $id has no '$key' in its footer")
        require(detail("ID") == id) { "Translation file for $id says its ID is ${detail("ID")}" }
        val info = TranslationInfo(
            id = id,
            name = detail("Name"),
            translator = detail("Translator"),
            language = detail("Language"),
            lastUpdate = detail("Last Update"),
            source = detail("Source"),
        )
        return Translation(info, file.passages)
    }

    // A footer detail looks like "#  Translator: Saheeh International": a hash, spaces, a key, a colon, the value.
    private val DETAIL_LINE = Regex("""#\s+(Name|Translator|Language|ID|Last Update|Source):\s*(.*)""")
}
