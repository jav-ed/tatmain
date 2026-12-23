package com.example.quran.feature.reader.share

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The card of an ayah as a picture (feature P9) through the whole app: only offered where the platform can share a picture, it shows the
 * Arabic and the translation as imported with the place and the credits, and what is handed over is a picture 1080 pixels wide in the colours of
 * the chosen look. The ayah is read from the imported file, nothing is typed.
 */
@OptIn(ExperimentalTestApi::class)
class ShareCardFlowTest : FlowTest() {
    // The Arabic of 2:34 as the imported file has it.
    private val arabic = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
        .first { it.startsWith("2|34|") }.substringAfter("2|34|")

    private class Pictures {
        val shared = mutableListOf<Pair<ImageBitmap, String>>()
        val sharer: ImageSharer = { image, name -> shared += image to name }
    }

    private fun SkikoComposeUiTest.openActionsOfTheFirstAyah() {
        // The translation is read in the background, and a card made before it is there has no translation on it.
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Loading the translation…").isEmpty() }
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
        assertShown("Ayah 34")
    }

    private fun SkikoComposeUiTest.openTheCard() {
        openActionsOfTheFirstAyah()
        onNodeWithText("Share as an image").performScrollTo().performClick()
        assertShown("Share the image")
    }

    private fun pixels(image: ImageBitmap): IntArray = IntArray(image.width * image.height).also { image.readPixels(it) }

    @Test
    fun withoutAPictureShareOnThePlatformTheActionsOfferNoCard() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
        openActionsOfTheFirstAyah()
        assertEquals(0, onAllNodesWithText("Share as an image").size)
    }

    @Test
    fun theCardShowsTheAyahAsImportedWithItsPlaceAndItsCredits() {
        val pictures = Pictures()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareImage = pictures.sharer) {
            openActionsOfTheFirstAyah()
            // The reader may show the ayah in a node of its own, so what the card adds is counted.
            val before = onAllNodesWithText(arabic).size
            onNodeWithText("Share as an image").performScrollTo().performClick()
            assertShown("Share the image")

            assertShown("Al-Baqara 2:34")
            assertShown("Arabic text: Tanzil Project, tanzil.net")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Translation: Rowwad Translation Center, QuranEnc.com", substring = true)).fetchSemanticsNodes().isNotEmpty() }
            assertEquals(before + 1, onAllNodesWithText(arabic).size, "the card does not show the Arabic as imported")
        }
    }

    @Test
    fun sharingHandsOverAPictureOfTheChosenLookAndClosesTheCard() {
        val pictures = Pictures()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareImage = pictures.sharer) {
            openTheCard()
            onNodeWithText("Paper").performClick()
            onNodeWithText("Share the image").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { pictures.shared.isNotEmpty() }
            val (image, name) = pictures.shared.single()
            assertEquals("tatmain-2-34.png", name)
            assertEquals(1080, image.width)
            assertTrue(image.height >= 1350, "the card is at least 4:5, it was ${image.width} by ${image.height}")
            val all = pixels(image)
            assertEquals(CardLook.Paper.background.toArgb(), all[0], "the corner has the background of the look")
            assertTrue(all.distinct().size > 20, "the picture has more than a plain background")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Share the image").isEmpty() }
        }
    }

    @Test
    fun theLookChosenIsKeptForTheNextCard() {
        val pictures = Pictures()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareImage = pictures.sharer) {
            openTheCard()
            onNodeWithText("Night").performClick()
            onNodeWithText("Share the image").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { pictures.shared.size == 1 }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Share the image").isEmpty() }

            openTheCard()
            onNodeWithText("Share the image").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { pictures.shared.size == 2 }
            assertEquals(CardLook.Night.background.toArgb(), pixels(pictures.shared[1].first)[0])
        }
    }

    @Test
    fun theTranslationCanBeLeftOffTheCard() {
        val pictures = Pictures()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareImage = pictures.sharer) {
            openTheCard()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Translation: Rowwad Translation Center, QuranEnc.com", substring = true)).fetchSemanticsNodes().isNotEmpty() }

            onNodeWithText("With the translation").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodes(hasText("Translation: Rowwad Translation Center, QuranEnc.com", substring = true)).fetchSemanticsNodes().isEmpty() }
            assertShown("Arabic text: Tanzil Project, tanzil.net")
        }
    }
}
