package com.example.quran.feature.dua

/**
 * What the reader saved of the duas, for the pages of the section: the ids of the saved duas, the newest first, and the way to save one or take it out. The entry fills it from the reader's own data and the
 * pages never touch the database. An id that this build's list does not hold is in [ids] too (it came in a backup made with another list, and it is the reader's own), so the pages show only the duas they know.
 */
class SavedDuas(val ids: List<String>, val set: (duaId: String, saved: Boolean) -> Unit) {
    private val held = ids.toSet()

    fun isSaved(duaId: String): Boolean = duaId in held
}
