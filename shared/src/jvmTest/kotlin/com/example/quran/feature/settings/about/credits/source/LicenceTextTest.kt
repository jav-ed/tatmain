package com.example.quran.feature.settings.about.credits.source

import com.example.quran.core.design.icons.LucideLicense
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LicenceTextTest {
    @Test
    fun aSingleBreakBecomesASpaceAndABlankLineStaysAParagraphBreak() {
        assertEquals("one two three\n\nfour five", unwrapParagraphs("one two\nthree\n\nfour\nfive"))
    }

    // The two licences ask for their copyright lines. That the credits draw them is a picture's work (offscreen.py).
    @Test
    fun theLicencesOfTheIconsNameTheirMakers() {
        val texts = LucideLicense.ISC + LucideLicense.MIT
        assertTrue("Copyright (c) 2026 Lucide Icons and Contributors" in texts, "Lucide is not named")
        assertTrue("Copyright (c) 2013-present Cole Bemis" in texts, "Feather is not named")
    }

    @Test
    fun aLicenceKeepsEveryWordAndOnlyTheWhiteSpaceBetweenTheWordsChanges() {
        for (licence in listOf(LucideLicense.ISC, LucideLicense.MIT)) {
            val shown = unwrapParagraphs(licence)
            assertEquals(licence.split(Regex("\\s+")), shown.split(Regex("\\s+")))
            assertFalse(shown.replace("\n\n", "").contains('\n'), "A line break is left inside a paragraph")
        }
    }
}
