package com.example.quran.core.model.words

/**
 * The names of pages that more than one feature names: the page's own title and every door to it (a menu row, a button) say the same word, so a reader and
 * whoever works on the app can point at a page by one name (owner, 2026-12-04). The features cannot import each other, so the name lives here once.
 */
object PageNames {
    const val OVERVIEW = "Overview"

    /** The page of the surahs, with the other ways to browse (juz, hizb, page, ruku) and the search. Once called "Quran", which the owner did not want (2026-12-04). */
    const val ALL_SURAHS = "All surahs"

    /** The sheet for moving between surahs, opened by the name of the surah in the reader and by a row of the player's "Go to" page (2026-12-11). */
    const val GO_TO_A_SURAH = "Go to a surah"
}
