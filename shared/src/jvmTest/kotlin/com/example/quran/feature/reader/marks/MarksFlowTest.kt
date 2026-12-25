package com.example.quran.feature.reader.marks

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.settings.ReaderMark
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The marks in the reader and the page of the menu where they are chosen (R10). Only labels and numbers are looked at. */
@OptIn(ExperimentalTestApi::class)
class MarksFlowTest : FlowTest() {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    // The title of the reader, as its top bar shows it: the number, then the transliterated name.
    private fun readerTitle(surah: Int) = "$surah. ${metadata.surah(surah).transliteratedName}"

    private fun storeWith(settings: ReadingSettings) = newStore().also { runBlocking { it.saveSettings(settings) } }

    @Test
    fun aProstrationIsNotedUnderItsAyahAndTheNoteSaysIfItIsRecommended() {
        val sajdah = metadata.sajdahs.first()
        val word = if (sajdah.obligatory) "obligatory" else "recommended"
        runApp(newStore(), ready = readerTitle(sajdah.start.surah), startRoutes = parseStartRoute("reader:${sajdah.start.surah}:${sajdah.start.ayah}")) {
            assertShown("Prostration · $word")
        }
    }

    @Test
    fun aJuzThatBeginsAtTheStartOfTheSurahShowsAStripAndTurningTheMarkOffRemovesIt() {
        val start = metadata.juzStarts.first { it.ayah == 1 }
        val juz = metadata.juzStarts.indexOf(start) + 1
        val name = readerTitle(start.surah)
        runApp(newStore(), ready = name, startRoutes = parseStartRoute("reader:${start.surah}:1")) {
            assertShown("Juz $juz")
        }
        runApp(storeWith(ReadingSettings(marks = emptySet())), ready = name, startRoutes = parseStartRoute("reader:${start.surah}:1")) {
            assertMissing("Juz $juz")
        }
    }

    @Test
    fun westernDigitsReplaceTheArabicIndicDigitsInTheStarOfAnAyah() {
        runApp(newStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1")) {
            assertEquals(1, onAllNodes(hasText("\u0661")).fetchSemanticsNodes().size, "the star of ayah 1 has the Arabic-Indic digit")
        }
        runApp(storeWith(ReadingSettings(digits = NumberDigits.Western)), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1")) {
            assertEquals(0, onAllNodes(hasText("\u0661")).fetchSemanticsNodes().size, "no Arabic-Indic digit is left")
            assertEquals(1, onAllNodes(hasText("1")).fetchSemanticsNodes().size)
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
