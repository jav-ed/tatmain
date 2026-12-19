package com.example.quran.feature.settings.about.contact

import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.contact.SupportContact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The contact page hands a letter to the reader's own email app: a tap on a reason gives the platform's link opener a mailto link to the support address, and a phone without an email app
 * (Android then refuses the link with an IllegalArgumentException) gets the state with the address to copy, never a silent nothing: a take-down request must not be lost without a sign.
 * The opener here stands in for the phone's, so that no email app opens on the machine that runs the test.
 */
@OptIn(ExperimentalTestApi::class)
class ContactFlowTest : FlowTest() {
    private class Links : UriHandler {
        val opened = mutableListOf<String>()
        var refuse = false

        override fun openUri(uri: String) {
            if (refuse) throw IllegalArgumentException("No app opens $uri")
            opened += uri
        }
    }

    @Test
    fun feedbackKeepsPublicReportsSeparateFromThePrivateDraft() {
        val links = Links()
        runApp(newStore(), ready = "Feedback", startRoutes = com.example.quran.navigation.parseStartRoute("news"), uriHandler = links) {
            assertTrue(links.opened.isEmpty())
            onNodeWithText("Report a bug").performScrollTo().performClick()
            assertEquals("https://github.com/jav-ed/tatmain/issues/new?template=bug.md", links.opened.single())
            onNodeWithText("Suggest an idea").performScrollTo().performClick()
            assertEquals("https://github.com/jav-ed/tatmain/issues/new?template=suggestion.md", links.opened.last())
            onNodeWithText("Known issues").performScrollTo().performClick()
            assertEquals("https://github.com/jav-ed/tatmain/issues", links.opened.last())
            val topics = listOf("Report a problem", "Suggest an improvement", "Credits and removal requests", "Questions about sources", "Something else")
            topics.forEach { label ->
                onNodeWithText(label).performScrollTo().performClick()
                assertTrue(links.opened.last().startsWith("mailto:${SupportContact.EMAIL}?subject="))
            }
            assertEquals(topics.size, links.opened.takeLast(topics.size).map { it.substringBefore("&body=") }.distinct().size)
            onNodeWithText("Releases").performScrollTo().performClick()
            assertEquals("https://github.com/jav-ed/tatmain/releases", links.opened.last())
            links.refuse = true
            onNodeWithText("Report a problem").performScrollTo().performClick()
            assertShown("No email app opened")
            assertDescribed(SupportContact.EMAIL)
        }
    }

    @Test
    fun aReasonOpensTheDraftInTheEmailAppAndAPhoneWithoutOneIsToldAndGetsTheAddress() {
        val links = Links()
        runApp(newStore(), uriHandler = links) {
            openSettingsFromAllSurahs()
            onNodeWithText("Contact us").performScrollTo().performClick()
            assertShown("What is it about?")
            assertShown("Ask or tell us something")
            assertShown("Tell us about a mistake")
            assertShown("About a source or credit")
            assertDescribed(SupportContact.EMAIL)

            onNodeWithText("Tell us about a mistake").performClick()
            assertEquals(1, links.opened.size)
            assertTrue(links.opened.single().startsWith("mailto:${SupportContact.EMAIL}?subject="))
            assertMissing("No email app opened")

            links.refuse = true
            onNodeWithText("About a source or credit").performClick()
            assertShown("No email app opened")

            onNodeWithContentDescription("Back").performClick()
            assertShown("Sources and credits")
        }
    }
}
