package com.example.quran.core.audio.timing

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

/** The file of ayah times is not what [AyahTimesParser] expects. [message] says what is wrong, in the developer's words. */
class BadTimesFile(message: String) : Exception(message)

/**
 * Reads the ayah times as the Timing API of MP3Quran.net sends them, kept byte for byte on the device: a list with one
 * object per ayah, holding `ayah`, `start_time` and `end_time` in milliseconds (and a rectangle and a page link that the
 * player does not need). It accepts exactly the ayat 1 to the surah's count in order, with times that never go back, and
 * stops on anything else, because follow-along on wrong times would show the wrong ayah. One other shape is read: a lead-in row in front of the ayat (see [withoutLeadIn]), as ten voices of
 * MP3Quran publish it. A table with any other count of rows is refused whole, never trimmed. Why, and what must never happen:
 * Project_Manag/Docs/Assets/Reciters/timing_Lead_In_Row.md, and known_Issues.md ("A surah that plays whole") in the same folder.
 */
object AyahTimesParser {
    fun parse(text: String, ayahCount: Int): AyahTimes {
        // A missing key, a value of the wrong kind and text that is no JSON at all each end as the same error.
        try {
            val published = Json.parseToJsonElement(text).jsonArray
            val rows = withoutLeadIn(published)
            if (rows.size != ayahCount) throw BadTimesFile("The times list ${published.size} ayat, the surah has $ayahCount")
            return timesOf(rows)
        } catch (failure: IllegalArgumentException) {
            throw BadTimesFile("The times cannot be read: ${failure.message}")
        } catch (failure: NoSuchElementException) {
            throw BadTimesFile("A row of the times lacks a field: ${failure.message}")
        }
    }

    /**
     * The rows of the ayat. A first row numbered 0 that runs from 0 ms exactly to where ayah 1 starts is set aside; nothing else is ever dropped, renumbered or moved. What sounds in it still belongs
     * to ayah 1 for the player ([AyahTimes.startOf], [AyahTimes.ayahAt]). The same rule accepts the table before it is offered (Quran_Resources, Code/Reciters/lead_in_row.py): keep both equal.
     */
    private fun withoutLeadIn(rows: JsonArray): List<JsonElement> {
        if (rows.size < 2) return rows
        val first = rows[0].jsonObject
        val second = rows[1].jsonObject
        val numbered = first.number("ayah") == 0L && second.number("ayah") == 1L
        val leadsIn = first.number("start_time") == 0L && first.number("end_time") > 0 && first.number("end_time") == second.number("start_time")
        return if (numbered && leadsIn) rows.drop(1) else rows
    }

    private fun JsonObject.number(key: String): Long = getValue(key).jsonPrimitive.long

    private fun timesOf(rows: List<JsonElement>): AyahTimes {
        var previousEnd = 0L
        val ends = ArrayList<Long>(rows.size)
        val starts = rows.mapIndexed { index, element ->
            val row: JsonObject = element.jsonObject
            val number = row.getValue("ayah").jsonPrimitive.int
            val start = row.getValue("start_time").jsonPrimitive.long
            val end = row.getValue("end_time").jsonPrimitive.long
            if (number != index + 1) throw BadTimesFile("Row ${index + 1} is for ayah $number")
            if (start < previousEnd || end <= start) throw BadTimesFile("Ayah $number runs from $start to $end after $previousEnd")
            previousEnd = end
            ends.add(end)
            start
        }
        return AyahTimes(starts, ends)
    }
}
