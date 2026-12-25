package com.example.quran.feature.settings.about

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import java.io.File
import kotlin.test.Test

/** The name of the app (Project_Manag/Docs/Brand/app_Name.md): explained at the foot of the sources page with the Arabic word from the imported text. The home and the page of all features carry the day and "Overview", not the name. */
@OptIn(ExperimentalTestApi::class)
class AboutNameFlowTest : FlowTest() {
    // The word of 13:28 as the imported file has it: the eleventh, read from the file, not typed.
    private val word = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
        .first { it.startsWith("13|28|") }.substringAfter("13|28|").split(' ')[10]

    @Test
    fun thePageOfAllFeaturesIsTitledByWhatItIsAndNotWithTheName() = runApp(newStore(), ready = "Overview", startRoutes = parseStartRoute("menu")) {
        assertShown("Overview")
        assertMissing("Tatmain")
        assertMissing("Quran")
    }

    @Test
    fun theSourcesPageShowsTheNameWithTheArabicWordOfTheFile() = runApp(newStore(), ready = "Sources and licences", startRoutes = parseStartRoute("credits:sources")) {
        onNodeWithText("Tatmain").performScrollTo()
        assertShown(word)
        onNodeWithText("Read the ayah").performScrollTo()
    }

    @Test
    fun theAyahOfTheNameOpensInTheReader() = runApp(newStore(), ready = "Sources and licences", startRoutes = parseStartRoute("credits:sources")) {
        // The meaning of the name stands under the kinds of the hub, so it is scrolled to first.
        onNodeWithText("Read the ayah").performScrollTo().performClick()
        assertShown("13. Ar-Ra'd")
    }
}
