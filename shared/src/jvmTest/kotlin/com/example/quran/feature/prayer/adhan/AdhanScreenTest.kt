package com.example.quran.feature.prayer.adhan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.example.quran.core.prayer.adhan.words.ours.AdhanPhrase
import com.example.quran.core.prayer.adhan.words.ListeningCue
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.adhan.words.ours.AdhanPhrases
import com.example.quran.core.prayer.adhan.words.ours.AdhanText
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

    private fun SkikoComposeUiTest.show(calling: Boolean, shown: AdhanShown?, showMeaning: Boolean = false, test: Boolean = false, quiet: Boolean = false, replay: (() -> Unit)? = null) {
        stops = 0
        setContent {
            QuranTheme(AppTheme.Light, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                // The light of the call moves; a still screen keeps the test free of a clock that never rests.
                CompositionLocalProvider(LocalSystemReducesMotion provides true) {
                    Box(Modifier.fillMaxSize()) {
                        AdhanScreen(if (test) null else Prayer.MAGHRIB, if (test) null else "17:44", shown, showMeaning, setOf(AdhanEffect.LightFromTheCall), calling, position = 1000, onStop = { stops++ }, quiet = quiet, onReplay = replay)
                    }
                }
            }
        }
    }

    @Test
    fun theCallNamesItsPrayerAndTimeAndStopsWithOneTap() = runSkikoComposeUiTest {
        show(calling = true, shown = null)
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Maghrib, 17:44")).assertIsDisplayed()
        assertEquals(0, onAllNodesOfText("Maghrib"))
        onNodeWithContentDescription(AdhanWords.STOP).performClick()
        assertEquals(1, stops)
    }

    @Test
    fun soundTestUsesThePlayerWithoutAnnouncingAPrayer() = runSkikoComposeUiTest {
        show(calling = true, shown = timed(), test = true)
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Adhan test")).assertIsDisplayed()
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        assertEquals(0, onAllNodesOfText("Maghrib"))
        assertEquals(0, onAllNodesOfText("17:44"))
        onNodeWithContentDescription(AdhanWords.STOP).performClick()
        assertEquals(1, stops)
    }

    @Test
    fun whileListeningOnlyThePhraseStaysVisible() = runSkikoComposeUiTest {
        show(calling = true, shown = timed(), quiet = true)
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        onNodeWithContentDescription(AdhanWords.STOP).assertDoesNotExist()
        assertEquals(0, onAllNodesOfText("Replay"))
    }

    @Test
    fun naturalCompletionKeepsWordsAndOffersReplayAndDone() = runSkikoComposeUiTest {
        var requests = 0
        show(calling = false, shown = timed(), replay = { requests++ })
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        onNodeWithContentDescription(AdhanWords.STOP).assertDoesNotExist()
        onNodeWithText("Replay").performClick()
        assertEquals(1, requests)
        onNodeWithText(AdhanWords.CLOSE).performClick()
        assertEquals(1, stops)
    }

    @Test
    fun aCallThatHasEndedSaysSoAndItsButtonCloses() = runSkikoComposeUiTest {
        show(calling = false, shown = timed())
        onNodeWithText(AdhanWords.ENDED).assertIsDisplayed()
        onNodeWithText(AdhanWords.CLOSE).performClick()
        assertEquals(1, stops)
    }

    @Test
    fun thePhraseCalledShowsItsTransliterationAndTheMeaningOnlyWhenAskedFor() = runSkikoComposeUiTest {
        show(calling = true, shown = timed())
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        assertEquals(0, onAllNodesOfText(LINE.meaning))
    }

    @Test
    fun withTheMeaningAskedForItStandsUnderThePhrase() = runSkikoComposeUiTest {
        show(calling = true, shown = timed(), showMeaning = true)
        onNodeWithText(LINE.meaning).assertIsDisplayed()
    }

    @Test
    fun onlyTheCurrentPhraseIsAnnounced() = runSkikoComposeUiTest {
        show(calling = true, shown = timed())
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        // A screen reader should hear only the current phrase.
        assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText(OTHER.transliteration)).fetchSemanticsNodes().size)
        assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText(AFTER.transliteration)).fetchSemanticsNodes().size)
    }

    @Test
    fun aVoiceWithoutCheckedTimesShowsEveryPhraseOnce() = runSkikoComposeUiTest {
        show(calling = true, shown = AdhanShown.Whole(listOf(LINE, OTHER)))
        onNodeWithText(LINE.transliteration).assertIsDisplayed()
        onNodeWithText(OTHER.transliteration).assertIsDisplayed()
    }

    @Test
    fun aStandardRecordingAtFajrNeverAddsTheExtraPhrase() {
        val extra = AdhanPhrase("salatu-khayr", "sample", "extra", "meaning", false)
        val text = AdhanText(
            AdhanPhrases(listOf(LINE, extra)), emptyMap())
        assertEquals(listOf(LINE), AdhanShown.untimed(text, Prayer.FAJR, includesFajr = false)?.lines)
        assertEquals(listOf(LINE, extra), AdhanShown.untimed(text, Prayer.FAJR, includesFajr = true)?.lines)
        assertEquals(listOf(LINE), AdhanShown.untimed(text, Prayer.MAGHRIB, includesFajr = true)?.lines)
    }

    private fun SkikoComposeUiTest.onAllNodesOfText(text: String): Int = onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size

    private companion object {
        fun timed() = AdhanShown.Timed(ListeningTimeline(listOf(ListeningCue(OTHER, 0), ListeningCue(LINE, 1000), ListeningCue(AFTER, 2000))))

        // Made-up stand-ins: no word of the adhan is typed here.
        val LINE = AdhanPhrase("LINE", draft = false, arabic = "first phrase as imported", transliteration = "First transliteration", meaning = "First meaning")
        val OTHER = AdhanPhrase("OTHER", draft = false, arabic = "second phrase as imported", transliteration = "Second transliteration", meaning = "Second meaning")
        val AFTER = AdhanPhrase("AFTER", draft = false, arabic = "third phrase as imported", transliteration = "Third transliteration", meaning = "Third meaning")
    }
}
