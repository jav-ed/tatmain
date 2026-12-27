package com.example.quran.core.language

import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.language.words.SharedTimeText
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What the build cannot check about the words: that a missing sentence is said in English, and the forms and marks a sentence gets when it is spoken. */
class WordsTest {
    @AfterTest
    fun backToEnglish() = runBlocking { Words.speak(InterfaceLanguage.English) }

    @Test
    fun aMissingSentenceIsSaidInEnglish() {
        runBlocking { Words.speak(InterfaceLanguage.German) }
        assertEquals("Hintergrund ändern", HomeText.changeBackground)
        assertEquals("Not there for Ali", Words.say("home.notThere", "Not there for {name}", "name" to "Ali"))
        assertEquals("1 thing", Words.counted("home.notThere", 1, mapOf("one" to "{count} thing", "other" to "{count} things")))
    }

    @Test
    fun aCountTakesTheFormOfTheLanguage() {
        assertEquals("1 slide", HomeText.slides(1))
        runBlocking { Words.speak(InterfaceLanguage.German) }
        assertEquals("1 Wischgeste", HomeText.slides(1))
        assertEquals("3 Wischgesten", HomeText.slides(3))
    }

    @Test
    fun aNameIsKeptApartInARightToLeftSentence() {
        runBlocking { Words.speak(InterfaceLanguage.Urdu) }
        assertEquals("\u2068Ali\u2069 7", Words.say("home.notThere", "{name} {count}", "name" to "Ali", "count" to 7))
    }

    @Test
    fun aRightToLeftSentenceMadeOfNamesSaysItsDirection() {
        runBlocking { Words.speak(InterfaceLanguage.Urdu) }
        assertEquals("\u200F\u2068Sunday\u2069، \u2068Rajab\u2069", SharedTimeText.weekdayDate("Sunday", "Rajab"))
    }

    @Test
    fun thePartsOfARightToLeftLineAreKeptApart() {
        assertNull(Words.partsFromTheRight("The Opening · 7"))
        runBlocking { Words.speak(InterfaceLanguage.Urdu) }
        assertEquals("\u200F\u2068The Opening\u2069 ·\u00A0\u20687\u2069", Words.partsFromTheRight("The Opening ·\u00A07"))
        assertNull(Words.partsFromTheRight("The Opening"))
    }
}
