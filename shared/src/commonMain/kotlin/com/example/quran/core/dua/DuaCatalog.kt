package com.example.quran.core.dua

import com.example.quran.core.model.QuranMetadata

/**
 * Every category and dua of the section, checked as a whole: ids are unique, every dua stands in a category that exists, no category is empty (it would be a page with nothing on it) and a
 * passage of the Quran lies inside its surah. The order of the lists is the order of the file, which is the order of the curation. A broken catalog stops the app with the dua that is wrong
 * and never shows a part of itself.
 */
class DuaCatalog(val categories: List<DuaCategory>, val duas: List<Dua>, metadata: QuranMetadata) {
    init {
        require(categories.isNotEmpty()) { "The duas file has no category" }
        categories.groupBy { it.id }.forEach { (id, same) -> require(same.size == 1) { "The category id $id is used ${same.size} times" } }
        // The two lists (a provider's and ours) are joined by the caller after each was checked on its own; an id in both stops here naming both, because ids are the keys of routes and of saved duas.
        duas.groupBy { it.id }.forEach { (id, same) -> require(same.size == 1) { "The dua id $id is used ${same.size} times, by ${same.joinToString(" and ") { it.origin.label }}" } }
        val known = categories.map { it.id }.toSet()
        for (dua in duas) {
            require(dua.categoryId in known) { "The dua ${dua.id} stands in the category ${dua.categoryId}, which the file does not have" }
            if (dua is Dua.FromQuran) {
                for (passage in dua.passages) {
                    val ayahCount = metadata.surah(passage.surah).ayahCount
                    require(passage.last.ayah <= ayahCount) { "The dua ${dua.id} ends at ${passage.last}, but surah ${passage.surah} has $ayahCount ayat" }
                }
            }
        }
        val used = duas.map { it.categoryId }.toSet()
        for (category in categories) require(category.id in used) { "The category ${category.id} has no dua" }
    }

    private val byId = duas.associateBy { it.id }

    fun category(id: String): DuaCategory = categories.firstOrNull { it.id == id } ?: error("The duas file has no category $id")

    fun dua(id: String): Dua = byId[id] ?: error("The duas file has no dua $id")

    fun inCategory(id: String): List<Dua> {
        // An unknown category is a bug of the caller and stops here with its name, not an empty list.
        category(id)
        return duas.filter { it.categoryId == id }
    }
}
