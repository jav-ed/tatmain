package com.example.quran.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReciterPicturesTest {
    private val line = "ar.husary|ar.husary.webp|Public domain||Someone|https://commons.wikimedia.org/wiki/File:Hussary.jpg"

    @Test
    fun aLineBecomesTheCreditOfItsReciterAndAPublicDomainPictureHasNoLicenceAddress() {
        val pictures = ReciterPictures.parse("$line\nar.other|ar.other.webp|CC BY-SA 4.0|https://creativecommons.org/licenses/by-sa/4.0|Author Two|https://commons.wikimedia.org/wiki/File:X.png\n")
        // Al-Husary's Mujawwad shows his picture too (theSameManInAnotherRecordingShowsHisPictureWithoutCountingItTwice).
        assertEquals(setOf("ar.husary", "ar.other", "ar.husarymujawwad"), pictures.credits.keys)
        assertEquals("", pictures.credits.getValue("ar.husary").licenceUrl)
        assertEquals("Author Two", pictures.credits.getValue("ar.other").author)
    }

    // Al-Husary's Mujawwad is the same man in another recording: it shows his picture, which stays one picture with one credit and one download.
    @Test
    fun theSameManInAnotherRecordingShowsHisPictureWithoutCountingItTwice() {
        val pictures = ReciterPictures.parse("$line\n")
        val shared = pictures.credits.getValue(Reciters.HusaryMujawwad.id)
        assertEquals(pictures.credits.getValue("ar.husary"), shared)
        assertEquals("ar.husary", shared.reciterId)
        assertEquals(1, pictures.allCredits.size)
        assertEquals(listOf(shared), pictures.galleries.getValue(Reciters.HusaryMujawwad.id))
        val own = "ar.husarymujawwad|ar.husarymujawwad.webp|Public domain||Someone|https://commons.wikimedia.org/wiki/File:Other.jpg"
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse("$line\n$own") }.message!!.contains("must hold none of its own"))
    }

    @Test
    fun aBrokenListStopsWithWhatIsWrongInsteadOfShowingAPictureWithoutItsCredit() {
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse("ar.husary|ar.husary.webp|Public domain") }.message!!.contains("six fields"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse(line.replace(".webp", ".png")) }.message!!.contains("WebP"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse(line.replace("Public domain", "")) }.message!!.contains("no licence"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse(line.replace("|Someone|", "||")) }.message!!.contains("no author"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse(line.replace("https://commons", "http://commons")) }.message!!.contains("https"))
        assertTrue(assertFailsWith<IllegalArgumentException> { ReciterPictures.parse("$line\n$line") }.message!!.contains("two pictures"))
    }
}
