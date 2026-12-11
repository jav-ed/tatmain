package com.example.quran.core.dua

/**
 * Where a dua of the Sunnah is reported: the [collection] (a book of hadith or a book of remembrances) and the [number] in it, written as the source writes it,
 * and the [grading] where the source gives one, in the source's own words. A dua with no source is not accepted: the section does not show a wording nobody can look up.
 */
data class DuaSource(val collection: String, val number: String, val grading: String? = null) {
    init {
        require(collection.isNotBlank()) { "A source has no collection" }
        require(number.isNotBlank()) { "The source in $collection has no number" }
        require(grading == null || grading.isNotBlank()) { "The source $collection $number has an empty grading" }
    }
}
