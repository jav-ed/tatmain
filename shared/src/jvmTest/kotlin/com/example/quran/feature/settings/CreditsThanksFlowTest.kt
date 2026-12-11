package com.example.quran.feature.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.quran.FlowTest
import com.example.quran.core.audio.Reciters
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.thanks
import com.example.quran.core.download.model.thanksWords
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test

/**
 * The pages of the credit tree thank every provider with the same sentence the install flow says, from the same list (owner, 2026-10-10; the tree is Project_Manag/Docs/Thanks/credits_Tree.md).
 * A kind page is a lazy list, so a thing further down is not on the page until it is scrolled to: [scrollTo] does that.
 */
@OptIn(ExperimentalTestApi::class)
class CreditsThanksFlowTest : FlowTest() {
    private fun SkikoComposeUiTest.scrollTo(matcher: SemanticsMatcher) = onNode(hasScrollAction()).performScrollToNode(matcher)

    private fun SkikoComposeUiTest.scrollTo(text: String, substring: Boolean = false) = scrollTo(hasText(text, substring = substring))

    @Test
    fun theTextAndTheAdhanRecordingsAreThankedWithTheSentenceOfTheInstallFlow() {
        runApp(newStore(), startRoutes = parseStartRoute("credits:text"), ready = "Quran text") {
            scrollTo(DataProvider.Tanzil.thanks())
            scrollTo("Terms: ${License.TanzilTranslation.short}.")
        }
        runApp(newStore(), startRoutes = parseStartRoute("credits:adhan"), ready = "Adhan voices") {
            scrollTo(DataProvider.Commons.thanks())
            // A voice from AlAdhan, part of the Islamic Network, is thanked with the du'a.
            scrollTo(DataProvider.AlAdhan.thanks())
        }
    }

    @Test
    fun aRecitationIsThankedLikeItsPackIsAfterTheDownloadTheSourceAndTheReciterTogetherAndTheDuaFollowsTheSource() {
        for (reciter in listOf(Reciters.Alafasy, Reciters.RaadAlKurdi)) {
            runApp(newStore(), startRoutes = parseStartRoute("credits:reciter:${reciter.id}"), ready = "Credits") {
                onNodeWithText(thanksWords(listOf(reciter.source.provider.displayName, reciter.name), reciter.source.provider.islamicInstitution)).performScrollTo()
            }
        }
    }

    @Test
    fun theQuranComplexOfTheFontsIsThankedWithTheDuaAndTheAuthorOfAmiriPlainly() = runApp(newStore(), startRoutes = parseStartRoute("credits:fonts"), ready = "Fonts") {
        // An Islamic institution by the owner's table (Project_Manag/Docs/Brand/thanks_And_Dua.md), so it gets the du'a, and the people behind the rest do not. The Uthmanic Hafs font and the
        // Indo-Pak font are by the same institution, so its sentence stands twice (the last font is scrolled to, so both are on the page when they are counted).
        scrollTo("Indo-Pak Nastaleeq text and font")
        onAllNodes(hasText("JazakAllahu khairan, King Fahd Glorious Quran Printing Complex. May Ar-Rahman accept from them and reward them in this life and the next.")).assertCountEquals(2)
        scrollTo("Thank you, Khaled Hosny and the Amiri Project Authors.")
    }

    @Test
    fun theProjectsAndCompaniesBehindTheSoftwareAreThankedPlainly() = runApp(newStore(), startRoutes = parseStartRoute("credits:software"), ready = "Software and icons") {
        scrollTo("Thank you, JetBrains, Google, Paul de Vrieze and the SQLDelight contributors.")
        scrollTo("Thank you, the Lucide contributors and Cole Bemis, who made Feather.")
    }

    @Test
    fun thePrayerTimesThankTheirCodeAndTheirPlacesPlainlyAndSayWhatWasChanged() = runApp(newStore(), startRoutes = parseStartRoute("credits:prayer"), ready = "Prayer times") {
        scrollTo("Thank you, Batoul Apps.")
        // GeoNames is a company and a project, not an Islamic institution: a plain thank you, and the change of the data said as the licence asks.
        scrollTo("Thank you, GeoNames.")
        scrollTo("We kept the name, the country, the point and the time zone of each, and changed some names and countries ourselves.", substring = true)
    }

    @Test
    fun theHubTheReciterPageAndTheSourcesAreHeadingsForAScreenReader() {
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        runApp(newStore(), startRoutes = parseStartRoute("credits"), ready = "Sources and credits") {
            onNode(hasText("What is in the app") and heading).performScrollTo()
        }
        runApp(newStore(), startRoutes = parseStartRoute("credits:reciter:${Reciters.Shuraim.id}"), ready = "Credits") {
            // "The photograph" or "The photographs", by how many the reciter has.
            for (text in listOf(Reciters.Shuraim.name, "The voice", "The photograph")) onNode(hasText(text, substring = true) and heading).performScrollTo()
        }
        runApp(newStore(), startRoutes = parseStartRoute("credits:software"), ready = "Software and icons") {
            scrollTo(hasText("Icons from Lucide") and heading)
        }
    }

    @Test
    fun theLicenceOfTheAdhanCodeIsOnThePageForItsNoticeToTravelWithTheCode() = runApp(newStore(), startRoutes = parseStartRoute("credits:prayer"), ready = "Prayer times") {
        scrollTo("Prayer times from Adhan")
        onNodeWithText("Read the Adhan license").performScrollTo().performClick()
        scrollTo("Copyright (c) 2016 Batoul Apps", substring = true)
    }
}
