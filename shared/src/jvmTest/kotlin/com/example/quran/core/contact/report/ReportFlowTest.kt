package com.example.quran.core.contact.report

import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.audio.spoken.SpokenLibrary
import com.example.quran.core.audio.spoken.SpokenPlace
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.streaming.StreamSource
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertTrue

/** A report that names the wrong ayah or the wrong reading sends us looking in the wrong place, and a letter that no app takes is lost: both ways to it are walked, with the place, the readings and the refusal. */
@OptIn(ExperimentalTestApi::class)
class ReportFlowTest : FlowTest() {
    private class Letters : UriHandler {
        val opened = mutableListOf<String>()
        var refuse = false
        override fun openUri(uri: String) {
            if (refuse) throw IllegalArgumentException("No app opens $uri")
            opened += URLDecoder.decode(uri.replace("+", "%2B"), Charsets.UTF_8)
        }
    }

    // Every reading lacks ayah 1.
    private val readings = object : SpokenLibrary {
        override fun isReady(voice: TranslationVoice) = true
        override suspend fun prepare(voice: TranslationVoice) = error("Already there")
        override fun placeOf(voice: TranslationVoice, ref: AyahRef) = if (ref.ayah == 1) null else SpokenPlace(StreamSource("https://d.quranenc.com/${voice.id}/$ref.mp3", null, 1), null, path = "Spoken/${voice.id}/$ref.mp3")
    }

    @Test
    fun theHeldAyahAndItsTranslationAreInTheLetterAndWithoutAnEmailAppItCanBeCopied() {
        val letters = Letters()
        runApp(perAyahStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1"), uriHandler = letters) {
            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
            onNodeWithText(SOMETHING_WRONG).performScrollTo().performClick()
            assertShown(WHAT_IS_WRONG)
            onNodeWithText("A mistake in the written text").performClick()
            val letter = letters.opened.single()
            assertTrue(letter.startsWith("mailto:${SupportContact.EMAIL}?subject=Tatmain: a mistake in the written text, ayah 1:1&body="), letter)
            assertTrue("Translation, written: " in letter && "read aloud" !in letter, letter)

            letters.refuse = true
            onNodeWithText("Something else").performClick()
            assertShown("No email app opened")
            assertShown("Copy the letter")
        }
    }
}
