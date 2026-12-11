package com.example.quran.core.audio.timing.qud

import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.audio.timing.SurahWords
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okio.ByteString.Companion.encodeUtf8

/** The times of one recitation of QUD, read and checked. A surah that cannot be used says why in [refused]; its times are never guessed or mended. */
class QudRecitation(private val times: Map<Int, AyahTimes>, private val refused: Map<Int, String>) {
    /** The times of [surah], or a [BadTimesFile] with the reason it cannot be used. */
    fun timesOf(surah: Int, ayahCount: Int): AyahTimes {
        val found = times[surah] ?: throw BadTimesFile(refused[surah] ?: "QUD's times do not hold surah $surah")
        if (found.ayahCount != ayahCount) throw BadTimesFile("QUD's times of surah $surah list ${found.ayahCount} ayat, the surah has $ayahCount")
        return found
    }
}

/**
 * Reads the two files of QUD's zip that the app needs (schema 3): `catalog.json` says which recordings were timed, `verse_timestamps.json` holds a row `[ref, start, end, canonical, silence]` for each
 * recited span. An ayah the reciter repeats has several rows, one of them canonical: that one is taken, as the published lists do. `select_voices.py` asks the same of the rows before a surah is offered.
 */
object QudTimesParser {
    /** [words] is the text of `word_timestamps.json`, read by [QudWordsParser]; its words go with the ayah times of the same surah. */
    fun parse(voice: QudVoice, catalog: String, times: String, words: String): QudRecitation = try {
        val addresses = Json.parseToJsonElement(catalog).jsonObject.getValue("audio").jsonObject.getValue("chapter_urls").jsonObject
            .entries.associate { (surah, address) -> surah.toInt() to address.jsonPrimitive.content }
        val file = Json.parseToJsonElement(times).jsonObject
        val meta = file.getValue("_meta").jsonObject
        fun expect(key: String, wanted: String) {
            val found = meta.getValue(key).jsonPrimitive.content
            if (found != wanted) throw BadTimesFile("The times of ${voice.recitation} have $key $found instead of $wanted")
        }
        expect("slug", voice.recitation)
        expect("schema_version", "3")
        expect("units", "ms")
        expect("riwayah", "hafs")
        recitation(voice, addresses, file.getValue("rows").jsonArray, QudWordsParser.parse(voice, words))
    } catch (failure: IllegalArgumentException) {
        throw BadTimesFile("The times of ${voice.recitation} cannot be read: ${failure.message}")
    } catch (failure: NoSuchElementException) {
        throw BadTimesFile("The times of ${voice.recitation} lack a field: ${failure.message}")
    } catch (failure: IndexOutOfBoundsException) {
        throw BadTimesFile("A row of the times of ${voice.recitation} is too short: ${failure.message}")
    }

    private fun recitation(voice: QudVoice, addresses: Map<Int, String>, rows: JsonArray, words: Map<Int, SurahWords>): QudRecitation {
        val canonical = rows.map { it.jsonArray }.filter { it[CANONICAL].jsonPrimitive.boolean }.groupBy({ it[REF].jsonPrimitive.content.substringBefore(':').toInt() }) { row ->
            Triple(row[REF].jsonPrimitive.content.substringAfter(':').toInt(), row[START].jsonPrimitive.long, row[END].jsonPrimitive.long)
        }
        val times = mutableMapOf<Int, AyahTimes>()
        val refused = mutableMapOf<Int, String>()
        for (surah in (1..SURAHS) - voice.notTaken) {
            val table = withHeard(canonical[surah].orEmpty(), voice.heard.filter { it.surah == surah }.map { it.ayah }.toSet())
            val address = addresses[surah]
            when {
                address == null || !timedHere(voice, surah, address) -> refused[surah] = "QUD's times of surah $surah are for another recording now"
                table.map { it.first } != (1..table.size).toList() || table.isEmpty() -> refused[surah] = "QUD's times of surah $surah do not list every ayah once and in order"
                else -> try {
                    times[surah] = AyahTimes(table.map { it.second }, table.map { it.third }, words[surah])
                } catch (shape: IllegalArgumentException) {
                    refused[surah] = "QUD's times of surah $surah: ${shape.message}"
                }
            }
        }
        return QudRecitation(times, refused)
    }

    /**
     * The rows with each [heard] ayah put in, from the end of the ayah before to the start of the one after. When a later release lists a heard ayah after all, its own row is taken; when a
     * neighbour is missing, the rows stay as they are and the check below refuses the surah. The fill is only for exactly the gap that was heard.
     */
    private fun withHeard(table: List<Triple<Int, Long, Long>>, heard: Set<Int>): List<Triple<Int, Long, Long>> {
        if (heard.isEmpty()) return table
        val byAyah = table.associateBy { it.first }
        if (heard.any { it in byAyah || it - 1 !in byAyah || it + 1 !in byAyah }) return table
        return (table + heard.map { Triple(it, byAyah.getValue(it - 1).third, byAyah.getValue(it + 1).second) }).sortedBy { it.first }
    }

    private fun timedHere(voice: QudVoice, surah: Int, address: String): Boolean {
        val name = "/${surah.toString().padStart(3, '0')}.mp3"
        return address.endsWith(name) && address.removeSuffix(name).encodeUtf8().sha256().hex() == voice.addresses
    }

    private const val REF = 0
    private const val START = 1
    private const val END = 2
    private const val CANONICAL = 3
    private const val SURAHS = 114
}
