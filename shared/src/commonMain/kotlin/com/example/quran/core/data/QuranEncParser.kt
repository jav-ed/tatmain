package com.example.quran.core.data

import com.example.quran.core.model.Explanations
import com.example.quran.core.model.Passages
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.Translation
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.model.TranslationInfo

/**
 * Reads a translation as QuranEnc.com publishes it in CSV: a first record that says what the file is, a record with the names of the columns, then one record per ayah in the order of the Quran,
 * `id,sura,aya,translation,footnotes`. Text and explanations are taken exactly as they are. Every number in a text must have its explanation and every explanation its number;
 * anything unexpected stops the app with an error that names the ayah and never prints its text.
 */
object QuranEncParser {
    fun parse(choice: TranslationChoice, content: String): Translation {
        val records = CsvRecords.parse(content.removePrefix(BYTE_ORDER_MARK))
        require(records.size > 2 && records[1] == COLUMNS) { "The file of ${choice.id} does not have the columns $COLUMNS" }
        val head = records[0].first()
        fun detail(key: String) = Regex("""#\s+$key:\s*(.*)""").find(head)?.groupValues?.get(1)?.trim() ?: error("The file of ${choice.id} has no '$key' in its head")
        val texts = List(SURAH_COUNT) { mutableListOf<String>() }
        val notes = List(SURAH_COUNT) { mutableListOf<List<String>>() }
        var last = 0 to 0
        for (record in records.drop(2)) {
            require(record.size == COLUMNS.size) { "The record after ${last.first}:${last.second} in ${choice.id} has ${record.size} fields" }
            val surah = record[1].toInt()
            val ayah = record[2].toInt()
            val inOrder = (surah == last.first && ayah == last.second + 1) || (surah == last.first + 1 && ayah == 1)
            require(inOrder) { "In ${choice.id} $surah:$ayah follows ${last.first}:${last.second}" }
            require(record[3].isNotEmpty()) { "$surah:$ayah of ${choice.id} has no text" }
            // Markup would be drawn as letters here, so a file that brings some must first be looked at.
            require('<' !in record[3]) { "$surah:$ayah of ${choice.id} holds markup" }
            texts[surah - 1] += record[3]
            notes[surah - 1] += explanations(Explanations.numbersIn(record[3]), record[4], "$surah:$ayah of ${choice.id}")
            last = surah to ayah
        }
        val info = TranslationInfo(
            id = choice.id, name = choice.name, translator = choice.name, language = detail("Language"), lastUpdate = detail("Last update"), source = detail("Source"), version = choice.version,
        )
        return Translation(info, Passages(texts), Explanations(notes))
    }

    // "[1] … [2] …", each on a line of its own. Looked for in their order, so a number inside an explanation cannot be taken for the next one unless it begins a line.
    private fun explanations(numbers: List<Int>, notes: String, place: String): List<String> {
        require(numbers == (1..numbers.size).toList()) { "The numbers in $place are $numbers" }
        if (numbers.isEmpty()) return emptyList<String>().also { require(notes.isBlank()) { "$place has explanations and no number in its text" } }
        val starts = START.findAll(notes).toList()
        require(starts.map { it.groupValues[1].toInt() } == numbers && starts.first().range.first == 0) { "The explanations of $place do not fit its numbers $numbers" }
        return starts.mapIndexed { index, start ->
            notes.substring(start.range.last + 1, starts.getOrNull(index + 1)?.range?.first ?: notes.length).also { require(it.isNotBlank()) { "An explanation of $place is empty" } }
        }
    }

    private const val BYTE_ORDER_MARK = "\uFEFF"
    private val COLUMNS = listOf("id", "sura", "aya", "translation", "footnotes")
    private val START = Regex("""(?:^|\s*\n\s*)\[(\d+)]\s+""")
}
