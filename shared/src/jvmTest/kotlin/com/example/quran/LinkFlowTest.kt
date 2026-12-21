package com.example.quran

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.quran.core.design.components.controls.buttons.CHANGE_VIEW
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test

/** A link from outside opens the reader at the place it names, with a way back (N9). Only titles are looked at. */
@OptIn(ExperimentalTestApi::class)
class LinkFlowTest : FlowTest() {
    @Test
    fun aLinkOpensTheReaderAtTheAyahAndBackReturnsToWhereTheAppWas() {
        runApp(newStore(), ready = CHANGE_VIEW, startRoutes = parseStartRoute("list"), link = "quran://read/18:10") {
            assertShown("18. Al-Kahf")

            onNodeWithContentDescription("Back").performClick()

            assertShown("Surah")
            assertMissing("18. Al-Kahf")
        }
    }

    @Test
    fun aLinkToARangeOpensTheReaderAtTheStartOfIt() {
        runApp(newStore(), ready = CHANGE_VIEW, startRoutes = parseStartRoute("list"), link = "quran://read/2:34-36") {
            assertShown("2. Al-Baqara")
        }
    }

    @Test
    fun aLinkThatNamesNothingTheQuranHasIsIgnoredAndTheAppStaysWhereItWas() {
        runApp(newStore(), startRoutes = parseStartRoute("list"), link = "quran://read/2:9999") {
            assertShown("Surah")
            assertMissing("2. Al-Baqara")
        }
    }
}
