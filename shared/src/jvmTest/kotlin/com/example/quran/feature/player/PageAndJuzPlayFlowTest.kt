package com.example.quran.feature.player

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.SpanPart
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.audio.juzSpanOf
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Listening to a whole juz from the sheet of a held ayah (A8), the one path through the row, the controller, the bar and the player sheet: the juz crosses into the next
 * surah, and the bar and the sheet say what plays. The logic of spans is in the fast tests of core/audio, so this is the only flow test (the coding skill asks for a
 * benefit above 6 for a test, and a flow test is slow). Only numbers, names and file names are looked at, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class PageAndJuzPlayFlowTest : FlowTest() {
    private val engine = FakeAudioEngine()
    private val player = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )
    private val held = AyahRef(2, 34)
    private val reciterName = Reciters.byId(ReadingSettings().reciterId).name

    private fun runReader(flow: SkikoComposeUiTest.() -> Unit) =
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), player = player, flow = flow)

    private fun SkikoComposeUiTest.hold() = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }

    private fun SpanPart.fileNames() = ayahs.map { "${surah.toString().padStart(3, '0')}${it.toString().padStart(3, '0')}.mp3" }

    private fun playedFiles() = engine.files.map { it.substringAfterLast('/') }

    @Test
    fun aJuzGoesOnIntoTheNextSurahAndTheSheetSaysWhichPartPlays() = runReader {
        val juz = metadata.juzSpanOf(held)
        assertEquals(true, juz.parts.size > 1, "juz of $held should cross surahs, it has ${juz.parts.size} parts")
        hold()

        onNodeWithContentDescription("Listen to juz ${metadata.juzOf(held)}").performClick()
        assertShown("${juz.title} · $reciterName", substring = true)
        engine.finish()

        // The second part is queued whole: the Bismillah first if it starts at the first ayah, then its ayat.
        assertTrue(playedFiles().takeLast(juz.parts[1].ayahs.count()) == juz.parts[1].fileNames(), playedFiles().toString())
        val second = juz.parts[1]
        val barLine = "Ayah ${second.ayahs.first} of ${metadata.surah(second.surah).ayahCount} · "
        assertShown(barLine, substring = true)

        onNodeWithText(barLine, substring = true).performClick()
        assertShown("Ayah ${second.ayahs.first} · ${juz.title}, part 2 of ${juz.parts.size}")
    }
}
