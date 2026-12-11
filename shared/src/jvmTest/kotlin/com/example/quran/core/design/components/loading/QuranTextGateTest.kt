package com.example.quran.core.design.components.loading

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import com.example.quran.core.data.KeyedTextParser
import com.example.quran.core.data.KfgqpcJsonParser
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.model.ArabicFold
import com.example.quran.core.model.Quran
import com.example.quran.core.model.QuranTextState
import com.example.quran.testing.AssetFiles
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Quran text comes after the tables of the Quran, so a screen that reads it is drawn through the gate (First run: Project_Manag/Docs/First_Run). Until the text is here the page keeps its
 * title and its way back and says the Quran is being prepared, and it opens by itself when the text arrives. The Quran is made from the held files and the check reads only names and counts, never text.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class QuranTextGateTest {
    private val quran: Quran = run {
        val metadata = TanzilMetadataParser.parse(AssetFiles.text("Text/Tanzil/quran-data.xml"))
        Quran(
            metadata,
            TanzilTextParser.parse(AssetFiles.text("Text/Tanzil/quran-uthmani.txt")).passages,
            TanzilTextParser.parse(AssetFiles.text("Text/Tanzil/quran-simple-clean.txt")).passages.map(ArabicFold::fold),
            KfgqpcJsonParser.parse(AssetFiles.text("Text/KFGQPC/HafsNastaleeq_Ver10.json"), metadata),
            KeyedTextParser.parse(AssetFiles.text("Text/QuranWBW/IP-M-ABA-WA.txt"), metadata),
        )
    }

    private val preparing = "Preparing Arabic (Quran)"

    // Less motion is asked for, so the light of the banner stands still and the test can settle.
    private fun SkikoComposeUiTest.show(content: @Composable () -> Unit) = setContent {
        QuranTheme(AppTheme.Light.colors, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
            CompositionLocalProvider(LocalSystemReducesMotion provides true, content = content)
        }
    }

    @Test
    fun aPageKeepsItsTitleAndWayBackUntilTheTextArrivesAndThenOpensByItself() = runSkikoComposeUiTest {
        var text by mutableStateOf<QuranTextState>(QuranTextState.Coming)
        var backs = 0
        show { QuranTextPage(text, title = "Al-Baqara", onBack = { backs++ }) { held -> QuranText("${held.metadata.surahs.size} surahs", QuranTheme.typography.body) } }

        onNodeWithText("Al-Baqara").assertExists()
        onNodeWithText(preparing).assertExists()
        onNodeWithText("114 surahs").assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs, "the way back works while the Quran is being prepared")

        text = QuranTextState.Available(quran)
        waitForIdle()
        onNodeWithText("114 surahs").assertExists()
        onNodeWithText(preparing).assertDoesNotExist()
    }

    @Test
    fun aPartOfAPageIsDrawnOnlyOnceTheTextIsHereAndTheCardStandsInItsPlaceUntilThen() = runSkikoComposeUiTest {
        var text by mutableStateOf<QuranTextState>(QuranTextState.Coming)
        show { QuranTextPart(text) { held -> QuranText("${held.metadata.surahs.size} surahs", QuranTheme.typography.body) } }

        onNodeWithText(preparing).assertExists()
        onNodeWithText("114 surahs").assertDoesNotExist()

        text = QuranTextState.Available(quran)
        waitForIdle()
        onNodeWithText("114 surahs").assertExists()
        onNodeWithText(preparing).assertDoesNotExist()
    }
}
