package com.example.quran.core.dua

/**
 * The two small choices of the first page of the duas, kept apart from the screen so that a test can hold them: which dua is today's, and which duas a typed word finds.
 */
object DuaLookup {
    /**
     * Today's dua: a plain rotation through the list by the day number, so everyone sees the same dua on the same day and the card never claims more than that (no "best", no ranking,
     * nothing worked out about the reader). The order of the list is the file's, so a refreshed list may move the rotation; the day after the last dua comes the first again.
     */
    fun today(duas: List<Dua>, epochDay: Long): Dua {
        require(duas.isNotEmpty()) { "There is no dua to pick today's dua from: the list is empty" }
        return duas[epochDay.mod(duas.size.toLong()).toInt()]
    }

    /**
     * The duas whose title holds every word the reader typed, in the order of the list. Case is ignored and a part of a word is enough ("forg" finds "Forgiveness"). Titles only, never the Arabic
     * or the translations: the app has its own search over the Quran, and a filter of titles must never touch the words of Ar-Rahman. A query with no word is a mistake of the caller,
     * who shows the normal page when the field is empty.
     */
    fun byTitle(duas: List<Dua>, query: String): List<Dua> {
        val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        require(words.isNotEmpty()) { "A search of the titles needs at least one word; the page shows its normal view when the field is empty" }
        return duas.filter { dua ->
            val title = dua.title.lowercase()
            words.all { it in title }
        }
    }
}
