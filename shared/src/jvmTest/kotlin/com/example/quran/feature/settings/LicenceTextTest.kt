package com.example.quran.feature.settings

import com.example.quran.core.design.icons.LucideLicense
import com.example.quran.feature.settings.about.credits.source.unwrapParagraphs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class LicenceTextTest {
    @Test
    fun aSingleBreakBecomesASpaceAndABlankLineStaysAParagraphBreak() {
        assertEquals("one two three\n\nfour five", unwrapParagraphs("one two\nthree\n\nfour\nfive"))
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
