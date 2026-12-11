// ORIGIN: ours. The choice, the titles and the plain words here are the app maker's own, not a provider's.
// The Arabic wording is the phrase as the named hadith gives it: pasted by the owner, never typed or changed by an agent.
// Rules and the register: Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md
package com.example.quran.core.dua.ours

import com.example.quran.core.dua.Dua
import com.example.quran.core.dua.DuaCategory
import com.example.quran.core.dua.DuaSource
import com.example.quran.core.dua.Origin
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Reads the file of the short duas of ours (Project_Manag/Docs/Dua/Short_Duas/marking_Ours.md): a category and rows with two blocks each, `ours` (the title, the plain meaning, our line on the worth,
 * the count) and `wording` (the Arabic as the named hadith gives it, which hadith, who supplied it, when the owner checked it). It is a reader of its own and never the provider's: the file has its own
 * form, every dua it gives is stamped [Origin.Ours], and a provider's file or a field this form does not know stops the load. A row that does not add up stops it with the id of the row and the way
 * out; [OwnDuaRules] holds what only ours must hold. The wording is kept exactly as the owner pasted it, like every text of the app, and the plain meaning becomes the dua's translation.
 */
object OwnDuasParser {
    private const val VERSION = 1
    private const val OURS = "ours"

    // Strict on purpose, as the provider's reader is: an unknown field means the file was made for another reader of it.
    private val json = Json { ignoreUnknownKeys = false }

    fun parse(content: String, drafts: Drafts): OwnDuas {
        val file = try {
            json.decodeFromString<OwnFile>(content)
        } catch (error: SerializationException) {
            throw IllegalStateException(
                "The short duas file is not in the expected form: ${error.message}. The provider's list has another form and its own reader (DuaCatalogParser); " +
                    "the file of ours has \"origin\", \"notice\", \"category\" and \"duas\", and each dua has the blocks \"ours\" and \"wording\"",
                error,
            )
        }
        require(file.version == VERSION) { "The short duas file is version ${file.version}, this app reads version $VERSION" }
        require(file.origin == OURS) {
            "The short duas file says its origin is ${file.origin?.let { "\"$it\"" } ?: "nothing"}, but only a file of ours is read here: it must say \"origin\": \"$OURS\""
        }
        require(!file.notice.isNullOrBlank()) { "The short duas file has no notice: the notice says whose choice the words are and who may change them" }
        require(file.duas.isNotEmpty()) { "The short duas file has no dua" }
        file.duas.groupBy { it.id }.forEach { (id, same) -> require(same.size == 1) { "The short dua id $id is used ${same.size} times in the file" } }

        val category = DuaCategory(file.category.id, file.category.title)
        val rows = file.duas.map { read(it, category.id, drafts) }
        return OwnDuas(category, rows.map { it.dua }, rows.filter { it.draft }.map { it.dua.id }.toSet())
    }

    private fun read(row: OwnRow, categoryId: String, drafts: Drafts): ReadRow {
        val id = row.id
        val status = requireNotNull(row.status) { "The short dua $id has no status: it is \"${OwnDuaRules.DRAFT}\" or \"${OwnDuaRules.CHECKED}\"" }
        val ours = requireNotNull(row.ours) { "The short dua $id has no \"ours\" block: its title, its plain meaning, its line on the worth and its count" }
        val wording = requireNotNull(row.wording) { "The short dua $id has no \"wording\" block: the Arabic as the hadith gives it, which hadith, who supplied it" }
        val from = requireNotNull(wording.from) { "The wording of the short dua $id does not say which hadith it comes from (wording.from)" }
        val title = requireNotNull(ours.title) { "The short dua $id has no title (ours.title)" }
        val meaning = requireNotNull(ours.meaning) { "The short dua $id has no plain meaning (ours.meaning): the reader needs it beside the Arabic" }
        val arabic = requireNotNull(wording.arabic) { "The short dua $id has no Arabic wording (wording.arabic): the owner pastes it, an agent never types it" }
        val collection = requireNotNull(from.collection) { "The wording of the short dua $id has no collection in wording.from" }
        val number = requireNotNull(from.number) { "The wording of the short dua $id has no number in wording.from" }

        val draft = OwnDuaRules.check(id, status, wording.suppliedBy, wording.checkedOn, wording.checkedSha256, drafts)
        val dua = Dua.FromSunnah(id, categoryId, title, arabic, meaning, ours.virtue, DuaSource(collection, number, from.grading), ours.count, Origin.Ours)
        return ReadRow(dua, draft)
    }
}

private class ReadRow(val dua: Dua.FromSunnah, val draft: Boolean)

// The blocks are nullable so that a missing field is named with the id of its row by OwnDuasParser, not by a decoder message that knows only a position in the file.
@Serializable
private class OwnFile(val version: Int, val origin: String? = null, val notice: String? = null, val category: OwnCategory, val duas: List<OwnRow>)

@Serializable
private class OwnCategory(val id: String, val title: String)

@Serializable
private class OwnRow(val id: String, val status: String? = null, val ours: OursBlock? = null, val wording: WordingBlock? = null)

@Serializable
private class OursBlock(val title: String? = null, val meaning: String? = null, val virtue: String? = null, val count: Int? = null)

@Serializable
private class WordingBlock(
    val arabic: String? = null,
    val from: FromBlock? = null,
    @SerialName("supplied_by") val suppliedBy: String? = null,
    @SerialName("checked_on") val checkedOn: String? = null,
    @SerialName("checked_sha256") val checkedSha256: String? = null,
)

@Serializable
private class FromBlock(val collection: String? = null, val number: String? = null, val grading: String? = null)
