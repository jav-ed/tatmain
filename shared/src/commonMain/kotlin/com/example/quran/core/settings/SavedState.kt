package com.example.quran.core.settings

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage

/**
 * What was saved from the last visit: the reading settings, the ayah the reader had reached, the recent searches, newest first.
 * [welcomed] says the first-run page (feature SD5) has been shown once, so it does not come back. [recentPlaces] is the history of places (feature P7), newest first.
 * [legacyFavorites] are the saved places that older versions kept in this file: they live in the database of the reader's own data now (see PersonalData), and what is found here is moved there once and taken out of this file.
 */
class SavedState(val settings: ReadingSettings, val lastPosition: AyahRef?, val legacyFavorites: Set<SavedPassage>, val recentSearches: List<String>, val welcomed: Boolean, val recentPlaces: List<AyahRef>)
