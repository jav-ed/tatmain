package com.example.quran.core.data

import com.example.quran.core.model.translation.Explanations
import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationInfo

/**
 * Reads a translation as QuranEnc.com publishes it in CSV: a first record that says what the file is, a record with the names of the columns, then one record per ayah in the order of the Quran,
 * `id,sura,aya,translation,footnotes`. Text and explanations are taken exactly as they are. Every number in a text must have its explanation and every explanation its number. Some texts begin
 * at 1 in every ayah and others count on through the surah;
 * anything unexpected stops the app with an error that names the ayah and never prints its text.
 */
object QuranEncParser {
    /** [id] and [name] are ours to know: a file does not name its translator. */
    fun parse(id: String, name: String, content: String): Translation {
        val records = CsvRecords.parse(content.removePrefix(BYTE_ORDER_MARK))
        require(records.size > 2 && records[1] == COLUMNS) { "The file of $id does not have the columns $COLUMNS" }
        val head = records[0].first()
        fun detail(key: String) = Regex("""#\s+$key:\s*(.*)""").find(head)?.groupValues?.get(1)?.trim() ?: error("The file of $id has no '$key' in its head")
        val texts = List(SURAH_COUNT) { mutableListOf<String>() }
        val notes = List(SURAH_COUNT) { mutableListOf<List<String>>() }
        var last = 0 to 0
        for (record in records.drop(2)) {
            require(record.size == COLUMNS.size) { "The record after ${last.first}:${last.second} in $id has ${record.size} fields" }
            val surah = record[1].toInt()
            val ayah = record[2].toInt()
            val inOrder = (surah == last.first && ayah == last.second + 1) || (surah == last.first + 1 && ayah == 1)
            require(inOrder) { "In $id $surah:$ayah follows ${last.first}:${last.second}" }
            require(record[3].isNotEmpty()) { "$surah:$ayah of $id has no text" }
            // Markup would be drawn as letters here, so a file that brings some must first be looked at.
            require('<' !in record[3]) { "$surah:$ayah of $id holds markup" }
            texts[surah - 1] += record[3]
            notes[surah - 1] += explanations(Explanations.numbersIn(record[3]), record[4], "$surah:$ayah of $id")
            last = surah to ayah
        }
        // The version comes from the file: a reader may hold an older one than our list names.
        val info = TranslationInfo(
            id = id, name = name, translator = name, language = detail("Language"), lastUpdate = detail("Last update"), source = detail("Source"),
            version = versionIn(head) ?: error("The file of $id names no version in its head"),
        )
        return Translation(info, Passages(texts), Explanations(notes))
    }

    /** The version in the [head] of a file: `# Last update: 2026-12-09 15:13:22 (v1.0.22-csv.1)`. */
    fun versionIn(head: String): String? = VERSION.find(head)?.groupValues?.get(1)

    // "[1] … [2] …", mostly each on a line of its own. A number must stand exactly once in the explanations, after a space or at the beginning, so it is never unclear where one begins.
    private fun explanations(numbers: List<Int>, notes: String, place: String): List<String> {
        if (numbers.isEmpty()) return emptyList<String>().also { require(notes.isBlank()) { "$place has explanations and no number in its text" } }
        require(numbers == List(numbers.size) { numbers.first() + it }) { "The numbers in $place are $numbers" }
        val found = START.findAll(notes).toList()
        val starts = numbers.map { number -> found.singleOrNull { it.groupValues[1].toInt() == number } ?: error("Explanation $number of $place does not stand there exactly once") }
        require(starts == starts.sortedBy { it.range.first } && notes.substring(0, starts.first().range.first).isBlank()) { "The explanations of $place do not fit its numbers $numbers" }
        return starts.mapIndexed { index, start ->
            // Only the space around an explanation goes, never a letter of it.
            notes.substring(start.range.last + 1, starts.getOrNull(index + 1)?.range?.first ?: notes.length).trim().also { require(it.isNotEmpty()) { "An explanation of $place is empty" } }
        }
    }

    private const val BYTE_ORDER_MARK = "\uFEFF"
    private val COLUMNS = listOf("id", "sura", "aya", "translation", "footnotes")
    private val START = Regex("""(?<!\S)\[(\d+)]""")
    private val VERSION = Regex("""\(v([\d.]+)-csv""")
}
