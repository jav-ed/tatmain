package com.example.quran.feature.personal.notes

import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.Note

/**
 * The notes that fit what was typed in the search of the Notes page (feature P4). Every word typed has to be found, in any order and
 * in any case, in the words of the note, in the names of its surah or in its place written like 2:34 or 2:5-9. Nothing typed gives all notes.
 * It looks at the reader's own words and at names and numbers, never at the text of the Quran.
 */
fun List<Note>.matching(query: String, metadata: QuranMetadata): List<Note> {
    val words = query.lowercase().split(' ', '\n', '\t').filter { it.isNotBlank() }
    if (words.isEmpty()) return this
    return filter { note ->
        val surah = metadata.surah(note.passage.surah)
        val haystack = "${note.body} ${surah.transliteratedName} ${surah.englishName} ${note.passage}".lowercase()
        words.all { it in haystack }
    }
}

/** Where a note lies, in words: "Al-Baqara · ayah 34", or "Al-Baqara · ayat 5 to 9". */
fun placeOf(passage: SavedPassage, metadata: QuranMetadata): String {
    val name = metadata.surah(passage.surah).transliteratedName
    return if (passage.isSingleAyah) SharedPlacesText.surahAyah(name, passage.first.ayah) else SharedPlacesText.surahAyat(name, passage.first.ayah, passage.last.ayah)
}
