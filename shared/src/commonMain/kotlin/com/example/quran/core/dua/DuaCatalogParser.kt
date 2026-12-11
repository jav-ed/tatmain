package com.example.quran.core.dua

import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Reads the duas file (Project_Manag/Docs/Dua/plan.md): categories, then duas. A dua from the Quran has a `quran` list of places ("2:5" or "2:5-6", surah and ayat) and nothing else of text; a dua
 * of the Sunnah has `arabic`, a `source`, a `count` and, where the source may be shown, a `translation`. A row that mixes the two, a field the file format does not know and a missing field
 * all stop the load with the id of the row: a guess about a dua could show a wrong wording. Every dua read here is a provider's ([Origin.Provider]); the short duas of ours have their own
 * file and their own reader (core/dua/ours), so the two can never be mistaken for each other.
 */
object DuaCatalogParser {
    private const val VERSION = 2

    // Strict on purpose: an unknown field means the file was made for another reader of it.
    private val json = Json { ignoreUnknownKeys = false }

    fun parse(content: String, metadata: QuranMetadata): DuaCatalog {
        val file = try {
            json.decodeFromString<DuasFile>(content)
        } catch (error: SerializationException) {
            throw IllegalStateException("The duas file is not in the expected form: ${error.message}. A file of the short duas of ours has its own reader (OwnDuasParser), not this one", error)
        }
        require(file.version == VERSION) { "The duas file is version ${file.version}, this app reads version $VERSION" }
        return DuaCatalog(file.categories.map { DuaCategory(it.id, it.title) }, file.duas.map(::dua), metadata)
    }

    private fun dua(row: DuaRow): Dua = if (row.quran != null) fromQuran(row, row.quran) else fromSunnah(row)

    private fun fromQuran(row: DuaRow, places: List<String>): Dua {
        require(row.arabic == null && row.translation == null && row.source == null && row.count == null) {
            "The dua ${row.id} is from the Quran, so it holds only its places: the text comes from the Quran text of the reader"
        }
        // SavedPassage.parse names what is wrong with the place but not the dua, so the row is named here.
        val passages = places.map { place ->
            try {
                SavedPassage.parse(place)
            } catch (error: RuntimeException) {
                throw IllegalStateException("The dua ${row.id} has the place \"$place\": ${error.message}", error)
            }
        }
        return Dua.FromQuran(row.id, row.category, row.title, passages, Origin.Provider)
    }

    private fun fromSunnah(row: DuaRow): Dua {
        val source = requireNotNull(row.source) { "The dua ${row.id} has neither a place in the Quran nor a source" }
        val arabic = requireNotNull(row.arabic) { "The dua ${row.id} is not from the Quran and has no Arabic wording" }
        val count = requireNotNull(row.count) { "The dua ${row.id} has no count" }
        // A provider's dua has no line of ours on its worth, so the virtue is null here.
        return Dua.FromSunnah(row.id, row.category, row.title, arabic, row.translation, null, DuaSource(source.collection, source.number, source.grading), count, Origin.Provider)
    }
}

@Serializable
private class DuasFile(val version: Int, val categories: List<CategoryRow>, val duas: List<DuaRow>)

@Serializable
private class CategoryRow(val id: String, val title: String)

@Serializable
private class DuaRow(
    val id: String,
    val category: String,
    val title: String,
    val quran: List<String>? = null,
    val arabic: String? = null,
    val translation: String? = null,
    val source: SourceRow? = null,
    val count: Int? = null,
)

@Serializable
private class SourceRow(val collection: String, val number: String, val grading: String? = null)
