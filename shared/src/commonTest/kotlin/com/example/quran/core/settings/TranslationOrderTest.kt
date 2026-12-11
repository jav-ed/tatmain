package com.example.quran.core.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The translations shown under the Arabic (R7): the chosen one first, the more ones after it, three at most, none twice. */
class TranslationOrderTest {
    private val english = ReadingSettings(translationId = "en.sahih")

    @Test
    fun theChosenTranslationComesFirstAndTheMoreOnesFollowInOrder() {
        val settings = english.withTranslationAdded("de.aburida").withTranslationAdded("ur.jalandhry")
        assertEquals(listOf("en.sahih", "de.aburida", "ur.jalandhry"), settings.shownTranslationIds)
        assertEquals("en.sahih", settings.translationId)
        assertEquals(listOf("de.aburida", "ur.jalandhry"), settings.extraTranslationIds)
    }

    @Test
    fun theSecondOneMovingUpBecomesTheChosenTranslation() {
        val settings = english.withTranslationAdded("de.aburida").withTranslationAdded("ur.jalandhry").withTranslationMovedUp("de.aburida")
        assertEquals(listOf("de.aburida", "en.sahih", "ur.jalandhry"), settings.shownTranslationIds)
        assertEquals("de.aburida", settings.translationId)
    }

    @Test
    fun theFirstOneCannotMoveUp() {
        assertFailsWith<IllegalStateException> { english.withTranslationAdded("de.aburida").withTranslationMovedUp("en.sahih") }
    }

    @Test
    fun takingTheChosenTranslationOutPromotesTheNextOne() {
        val settings = english.withTranslationAdded("de.aburida").withTranslationRemoved("en.sahih")
        assertEquals("de.aburida", settings.translationId)
        assertEquals(emptyList(), settings.extraTranslationIds)
    }

    @Test
    fun pickingAnotherChosenTranslationReplacesTheChosenOneAndKeepsTheMoreOnes() {
        val settings = english.withTranslationAdded("de.aburida").withTranslationAdded("ur.jalandhry")
        assertEquals(listOf("fr.hamidullah", "de.aburida", "ur.jalandhry"), settings.withChosenTranslation("fr.hamidullah").shownTranslationIds)
        // One of the more ones picked as the chosen one is not shown twice.
        assertEquals(listOf("ur.jalandhry", "de.aburida"), settings.withChosenTranslation("ur.jalandhry").shownTranslationIds)
    }

    @Test
    fun choosingNoTranslationTakesTheMoreOnesAwayToo() {
        val settings = english.withTranslationAdded("de.aburida").withChosenTranslation(null)
        assertEquals(null, settings.translationId)
        assertEquals(emptyList(), settings.extraTranslationIds)
    }

    @Test
    fun aFourthTranslationOrOneThatIsShownAlreadyIsAMistake() {
        val full = english.withTranslationAdded("de.aburida").withTranslationAdded("ur.jalandhry")
        assertFailsWith<IllegalStateException> { full.withTranslationAdded("fr.hamidullah") }
        assertFailsWith<IllegalStateException> { english.withTranslationAdded("en.sahih") }
        assertFailsWith<IllegalStateException> { ReadingSettings(translationId = null).withTranslationAdded("de.aburida") }
    }

    @Test
    fun settingsThatShowOneTranslationTwiceOrTooManyOrWithoutAChosenOneAreRefused() {
        assertFailsWith<IllegalArgumentException> { ReadingSettings(translationId = "en.sahih", extraTranslationIds = listOf("en.sahih")) }
        assertFailsWith<IllegalArgumentException> { ReadingSettings(translationId = "en.sahih", extraTranslationIds = listOf("a", "b", "c")) }
        assertFailsWith<IllegalArgumentException> { ReadingSettings(translationId = null, extraTranslationIds = listOf("de.aburida")) }
    }
}
