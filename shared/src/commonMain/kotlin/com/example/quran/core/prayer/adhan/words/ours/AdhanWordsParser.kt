// ORIGIN: ours. Reads our files of the words of the adhan and of the phrase times of each voice. Rules: Project_Manag/Docs/Azan/Adhan/Words/linker_Words.md
package com.example.quran.core.prayer.adhan.words.ours

import com.example.quran.core.dua.ours.Drafts
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Reads `files/adhan/adhan_words.json` and `files/adhan/phrase_times.json`, both ours. A reader of its own and not the one of the short duas: there the owner pastes every wording, here the Arabic is cut by
 * script from a published hadith text (`supplied_by: "source"`, the owner's choice of 2026-12-03). A row or a voice the owner has not checked is a draft: a test or debug build shows it ([Drafts.Allowed]),
 * a public build leaves it out ([Drafts.Refused]) — the screen then shows no words, or the whole adhan untimed, never a wording or a timing nobody has checked. A file in another form stops the load.
 */
object AdhanWordsParser {
    private const val VERSION = 1
    private const val OURS = "ours"
    private const val DRAFT = "draft"
    private const val CHECKED = "checked"
    private const val SOURCE = "source"

    private val json = Json { ignoreUnknownKeys = false }

    fun words(content: String, drafts: Drafts): AdhanPhrases {
        val file = decode<WordsFile>(content, "words of the adhan")
        checkHead(file.version, file.origin, file.notice, "words of the adhan")
        require(file.category.id == "adhan") { "The words of the adhan file is for the category '${file.category.id}', not 'adhan'" }
        file.duas.groupBy { it.id }.forEach { (id, same) -> require(same.size == 1) { "The adhan phrase $id is in the file ${same.size} times" } }
        val phrases = file.duas.map { row ->
            val draft = isDraft(row.status, "The adhan phrase ${row.id}")
            require(row.wording.suppliedBy == SOURCE) {
                "The Arabic of the adhan phrase ${row.id} says it was supplied by \"${row.wording.suppliedBy}\": it is cut by script from the hadith text (\"$SOURCE\"), never typed by an agent"
            }
            require(row.wording.arabic.isNotBlank()) { "The adhan phrase ${row.id} has no Arabic: adhan_source.py cuts it from the hadith text" }
            AdhanPhrase(row.id, row.wording.arabic, row.ours.title, row.ours.meaning, draft)
        }
        return AdhanPhrases(phrases.filter { !it.draft || drafts == Drafts.Allowed })
    }

    fun times(content: String, drafts: Drafts): Map<String, VoiceTimes> {
        val file = decode<TimesFile>(content, "phrase times of the adhan")
        checkHead(file.version, file.origin, file.notice, "phrase times of the adhan")
        return file.voices.mapNotNull { (voice, entry) ->
            val draft = isDraft(entry.status, "The phrase times of the voice $voice")
            if (draft && drafts == Drafts.Refused) null
            else voice to VoiceTimes(voice, entry.phrases.map { TimedPhrase(it.phrase, it.startMs, it.endMs) }, draft)
        }.toMap()
    }

    private fun isDraft(status: String, what: String): Boolean {
        require(status == DRAFT || status == CHECKED) { "$what has the status \"$status\": it is \"$DRAFT\" or \"$CHECKED\"" }
        return status == DRAFT
    }

    private fun checkHead(version: Int, origin: String, notice: String, what: String) {
        require(version == VERSION) { "The file of the $what is version $version, this app reads version $VERSION" }
        require(origin == OURS) { "The file of the $what says its origin is \"$origin\": only a file of ours is read here" }
        require(notice.isNotBlank()) { "The file of the $what has no notice: it says whose words and measures these are" }
    }

    private inline fun <reified T> decode(content: String, what: String): T = try {
        json.decodeFromString<T>(content)
    } catch (error: SerializationException) {
        throw IllegalStateException("The file of the $what is not in the expected form: ${error.message}. Its writer is in Code/Development (adhan_source.py, phrase_file.py)", error)
    }
}

@Serializable
private class WordsFile(val version: Int, val origin: String, val notice: String, val category: WordsCategory, val duas: List<WordsRow>)

@Serializable
private class WordsCategory(val id: String, val title: String)

@Serializable
private class WordsRow(val id: String, val status: String, val ours: OursLines, val wording: Wording)

@Serializable
private class OursLines(val title: String, val meaning: String)

@Serializable
private class Wording(
    val arabic: String,
    val from: WordingFrom,
    @SerialName("supplied_by") val suppliedBy: String,
    @SerialName("checked_on") val checkedOn: String? = null,
    @SerialName("checked_sha256") val checkedSha256: String? = null,
)

@Serializable
private class WordingFrom(val collection: String, val number: String, val grading: String, val text: String, val words: String)

@Serializable
private class TimesFile(val version: Int, val origin: String, val notice: String, val voices: Map<String, VoiceEntry>)

@Serializable
private class VoiceEntry(val status: String, @SerialName("checked_on") val checkedOn: String? = null, val phrases: List<PhraseEntry>)

@Serializable
private class PhraseEntry(val phrase: String, @SerialName("start_ms") val startMs: Int, @SerialName("end_ms") val endMs: Int)

/** The words and the phrase times this build ships, read once. [drafts] is the platform's: test and debug builds show what the owner has not checked yet, a public build does not. */
class AdhanText(val words: AdhanPhrases, val times: Map<String, VoiceTimes>) {
    companion object {
        suspend fun load(drafts: Drafts): AdhanText = AdhanText(
            AdhanWordsParser.words(com.example.quran.resources.Res.readBytes("files/adhan/adhan_words.json").decodeToString(throwOnInvalidSequence = true), drafts),
            AdhanWordsParser.times(com.example.quran.resources.Res.readBytes("files/adhan/phrase_times.json").decodeToString(throwOnInvalidSequence = true), drafts),
        )
    }
}
