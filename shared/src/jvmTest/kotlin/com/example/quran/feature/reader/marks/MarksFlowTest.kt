package com.example.quran.feature.reader.marks

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.settings.ReaderMark
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test

/** The marks in the reader and the page of the menu where they are chosen (R10). Only labels and numbers are looked at. */
@OptIn(ExperimentalTestApi::class)
class MarksFlowTest : FlowTest() {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    // The title of the reader, as its top bar shows it: the number, then the transliterated name.
    private fun readerTitle(surah: Int) = "$surah. ${metadata.surah(surah).transliteratedName}"

    @Test
    fun aProstrationIsNotedUnderItsAyahAndTheNoteSaysIfItIsRecommended() {
        val sajdah = metadata.sajdahs.first()
        val word = if (sajdah.obligatory) "obligatory" else "recommended"
        runApp(newStore(), ready = readerTitle(sajdah.start.surah), startRoutes = parseStartRoute("reader:${sajdah.start.surah}:${sajdah.start.ayah}")) {
            assertShown("Prostration · $word")
        }
    }

    @Test
    fun theMarksPageOfTheSettingsTurnsEachMarkOnAndOffAndSavesTheChoice() {
        val store = newStore()
        runApp(store) {
            openSettingsFromAllSurahs()
            assertShown("Prostration, Juz")
            onNodeWithText("Reading marks").performScrollTo().performClick()

            // Page is off at first, Juz is on.
            onNodeWithText("Page").performClick()
            onNodeWithText("Juz").performClick()
            onNodeWithText("Western").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) {
                val saved = runBlocking { store.load() }.settings
                saved.marks == setOf(ReaderMark.Sajdah, ReaderMark.Page) && saved.digits == NumberDigits.Western
            }
        }
    }
}
