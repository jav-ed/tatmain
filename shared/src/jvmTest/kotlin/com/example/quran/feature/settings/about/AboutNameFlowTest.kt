package com.example.quran.feature.settings.about

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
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
    fun theSourcesPageShowsTheNameWithTheArabicWordOfTheFile() = runApp(newStore(), ready = "Sources and licences", startRoutes = parseStartRoute("credits:sources")) {
        onNodeWithText("Tatmain").performScrollTo()
        assertShown(word)
        onNodeWithText("Read the ayah").performScrollTo()
    }
}
