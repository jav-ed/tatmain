package com.example.quran.core.data

import com.example.quran.core.model.Passages
import com.example.quran.core.model.QuranMetadata
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads a text of the King Fahd Complex in its JSON form (the Nastaleeq text, feature R18): an array of every ayah in the order of the Quran, each as `[text, number]`,
 * the number running from 1 to 6236. The file holds no surah and ayah of its own, so the ayat are numbered from the structure data ([metadata]) and checked against it:
 * the count of the whole Quran, and the running number of every ayah. The text of each ayah is taken exactly as the file has it (the JSON escapes decoded, nothing else), never
 * trimmed, normalized or re-encoded, because the Quran text must never change.
 *
 * Anything unexpected stops the app with an error that names the ayah, never prints its text: a guess could alter or lose text.
 */
object KfgqpcJsonParser {
    fun parse(content: String, metadata: QuranMetadata): Passages {
        val entries = Json.parseToJsonElement(content) as? JsonArray ?: error("The text is not a JSON array of ayat")
        val expected = metadata.surahs.sumOf { it.ayahCount }
        require(entries.size == expected) { "The text has ${entries.size} ayat, the structure data has $expected" }

        var index = 0
        val bySurah = metadata.surahs.map { surah ->
            List(surah.ayahCount) { ayah ->
                index++
                val where = "${surah.number}:${ayah + 1}"
                val entry = entries[index - 1].jsonArray
                require(entry.size == 2) { "Ayah $where is not a [text, number] pair" }
                val text = entry[0] as? JsonPrimitive
                require(text != null && text.isString) { "Ayah $where has no text" }
                require(text.content.isNotEmpty()) { "Ayah $where has an empty text" }
                require(entry[1].jsonPrimitive.int == index) { "Ayah $where has the running number ${entry[1]} where $index was expected" }
                text.content
            }
        }
        return Passages(bySurah)
    }
}
