package com.example.quran.feature.surahsheet

import com.example.quran.core.model.SurahInfo

/**
 * Which door opened the sheet "Go to a surah", and so what a choice does (2026-12-11): from the name of the surah in the reader the reader is reading, and maybe nothing plays, so a surah is
 * opened to read; from the "Go to" page of the player it is played. One sheet, its verb set by the door that opened it.
 */
enum class SurahDoor(val verb: String, private val doing: String) {
    Reader("Open", "You are reading"),
    Player("Play", "You are listening to"),
    ;

    /** The line under the title: where the reader or the listener is. */
    fun context(surah: SurahInfo): String = "$doing ${surah.number}. ${surah.transliteratedName}, revealed in ${surah.revelationPlace.placeName}"
}
