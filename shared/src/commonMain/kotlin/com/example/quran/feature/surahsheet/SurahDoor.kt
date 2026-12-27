package com.example.quran.feature.surahsheet

import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.SurahInfo

/**
 * Which door opened the sheet "Go to a surah", and so what a choice does (2026-12-11): from the name of the surah in the reader the reader is reading, and maybe nothing plays, so a surah is
 * opened to read; from the "Go to" page of the player it is played. One sheet, its verb set by the door that opened it.
 */
enum class SurahDoor(private val named: (surah: String) -> String, private val verbWords: () -> String, private val context: (number: Int, surah: String, place: String) -> String) {
    Reader({ SurahsListText.openNamed(it) }, { SharedActionsText.open }, { number, surah, place -> SurahsListText.reading(number, surah, place) }),
    Player({ SurahsListText.playNamed(it) }, { SharedActionsText.play }, { number, surah, place -> SurahsListText.listening(number, surah, place) }),
    ;

    val verb: String get() = verbWords()

    /** What the button of one surah says: "Open Al-Kahf". */
    fun verb(surah: SurahInfo): String = named(surah.transliteratedName)

    /** The line under the title: where the reader or the listener is. */
    fun context(surah: SurahInfo): String = context(surah.number, surah.transliteratedName, surah.revelationPlace.placeName)
}
