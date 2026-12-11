package com.example.quran.feature.prayer.adhan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.model.Prayer
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The adhan screen says which prayer is called and when, has one control that stops the call, and once the call is over says so and closes. Its phrases are made-up words here: the Arabic of the
 * adhan is imported from the hadith and never typed, also not in a test.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class AdhanScreenTest {
    private var stops = 0

    private fun SkikoComposeUiTest.show(calling: Boolean, shown: AdhanShown?, showMeaning: Boolean = false) {
        stops = 0
        setContent {
            QuranTheme(AppTheme.Light.colors, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                // The light of the call moves; a still screen keeps the test free of a clock that never rests.
                CompositionLocalProvider(LocalSystemReducesMotion provides true) {
                    Box(Modifier.fillMaxSize()) {
                        AdhanScreen(Prayer.MAGHRIB, "17:44", shown, showMeaning, setOf(AdhanEffect.LightFromTheCall), calling, AdhanScenery(Color.Black, Color.DarkGray, Color.White) {}, onStop = { stops++ })
                    }
                }
            }
        }
    }

    @Test
    fun theCallNamesItsPrayerAndTimeAndStopsWithOneTap() = runSkikoComposeUiTest {
        show(calling = true, shown = null)
        onNodeWithText("Maghrib").assertIsDisplayed()
        onNodeWithText("17:44").assertIsDisplayed()
        onNodeWithText(AdhanWords.STOP).performClick()
        assertEquals(1, stops)
    }

    @Test
    fun aCallThatHasEndedSaysSoAndItsButtonCloses() = runSkikoComposeUiTest {
        show(calling = false, shown = AdhanShown.Calling(null, LINE, null))
        onNodeWithText(AdhanWords.ENDED).assertIsDisplayed()
        onNodeWithText(AdhanWords.CLOSE).performClick()
        assertEquals(1, stops)
    }

    @Test
    fun thePhraseCalledShowsItsTransliterationAndTheMeaningOnlyWhenAskedFor() = runSkikoComposeUiTest {
        show(calling = true, shown = AdhanShown.Calling(null, LINE, null))
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        assertEquals(0, onAllNodesOfText(LINE.meaning))
    }

    @Test
    fun withTheMeaningAskedForItStandsUnderThePhrase() = runSkikoComposeUiTest {
        show(calling = true, shown = AdhanShown.Calling(null, LINE, null), showMeaning = true)
        onNodeWithText(LINE.meaning).assertIsDisplayed()
    }

    @Test
    fun thePhraseCalledIsReadOutAndItsNeighboursAreOnlyContext() = runSkikoComposeUiTest {
        show(calling = true, shown = AdhanShown.Calling(OTHER, LINE, AFTER))
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        // The phrase before and the one after are drawn around it, quieter, and a screen reader is told only the phrase called.
        assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText(OTHER.transliteration)).fetchSemanticsNodes().size)
        assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText(AFTER.transliteration)).fetchSemanticsNodes().size)
    }

    @Test
    fun aVoiceWithoutCheckedTimesShowsEveryPhraseOnce() = runSkikoComposeUiTest {
        show(calling = true, shown = AdhanShown.Whole(listOf(LINE, OTHER)))
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        onNodeWithText(OTHER.transliteration).assertIsDisplayed()
    }

    private fun SkikoComposeUiTest.onAllNodesOfText(text: String): Int = onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size

    private companion object {
        // Made-up stand-ins: no word of the adhan is typed here.
        val LINE = AdhanLine(arabic = "first phrase as imported", transliteration = "First transliteration", meaning = "First meaning")
        val OTHER = AdhanLine(arabic = "second phrase as imported", transliteration = "Second transliteration", meaning = "Second meaning")
        val AFTER = AdhanLine(arabic = "third phrase as imported", transliteration = "Third transliteration", meaning = "Third meaning")
    }
}
