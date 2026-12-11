package com.example.quran.navigation

import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a link from outside can name (N9), on made-up surahs of 20 ayat. A wrong link is ignored and never stops the app. */
class ReaderLinkTest {
    private val metadata = testMetadata(ayahCount = 20)

    @Test
    fun anAyahAndARangeAreRead() {
        assertEquals(LinkedPlace(2, 14, 14), parseReaderLink("quran://read/2:14", metadata))
        assertEquals(LinkedPlace(2, 14, 18), parseReaderLink("quran://read/2:14-18", metadata))
        assertEquals(LinkedPlace(114, 20, 20), parseReaderLink("  quran://read/114:20 ", metadata))
    }

    @Test
    fun aPlaceTheQuranDoesNotHaveIsIgnored() {
        assertNull(parseReaderLink("quran://read/0:1", metadata))
        assertNull(parseReaderLink("quran://read/115:1", metadata))
        assertNull(parseReaderLink("quran://read/2:0", metadata))
        assertNull(parseReaderLink("quran://read/2:21", metadata))
        assertNull(parseReaderLink("quran://read/2:5-21", metadata))
        assertNull(parseReaderLink("quran://read/2:9-5", metadata))
    }

    @Test
    fun textThatIsNotALinkOfThisAppIsIgnored() {
        for (text in listOf("", "2:14", "https://example.com/2:14", "quran://read/", "quran://read/2", "quran://read/2:14:3", "quran://listen/2:14", "quran://read/2:14-", "quran://read/a:b", "quran://read/2:14 and more", "quran://read/9999999999:1")) {
            assertNull(parseReaderLink(text, metadata), "'$text'")
        }
    }

    @Test
    fun theStartRouteOfTheDevelopmentAidTakesARangeToo() {
        assertEquals(listOf(HomePage, MainMenu, SurahList, Reader(2, 34, 40)), parseStartRoute("reader:2:34-40"))
        assertEquals(listOf(HomePage, MainMenu, SurahList, Reader(2, 34, 34)), parseStartRoute("reader:2:34"))
    }
}
