package com.example.quran.feature.reader.share

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The sheets that send a passage out are held in a state that the reader saves with its own and the page of a dua saves alone: what is saved comes back as it was, so a turn of the phone keeps an open sheet, and
 * a value that is missing stops with its name. The passages are only numbers of surahs and ayat.
 */
class PassageSharingStateTest {
    private val closedAt = SavedPassage(AyahRef(1, 1))

    @Test
    fun whatIsSavedComesBackAsItWas() {
        val state = PassageSharingState(closedAt)
        state.openShare(SavedPassage(AyahRef(2, 5), AyahRef(2, 6)))
        state.openCard(SavedPassage(AyahRef(18, 10)))
        state.cardLook = CardLook.Night
        state.cardWithTranslation = false

        val back = PassageSharingState(closedAt).also { it.restoreFrom(state.toSaved()) }

        assertTrue(back.shareOpen)
        assertEquals(SavedPassage(AyahRef(2, 5), AyahRef(2, 6)), back.sharePassage)
        assertTrue(back.cardOpen)
        assertEquals(SavedPassage(AyahRef(18, 10)), back.cardPassage)
        assertEquals(CardLook.Night, back.cardLook)
        assertFalse(back.cardWithTranslation)
    }

    @Test
    fun aValueThatIsMissingStopsWithItsName() {
        val saved = PassageSharingState(closedAt).toSaved() - "cardLook"

        val stopped = assertFailsWith<IllegalStateException> { PassageSharingState(closedAt).restoreFrom(saved) }

        assertTrue(stopped.message!!.contains("cardLook"), stopped.message)
    }
}
