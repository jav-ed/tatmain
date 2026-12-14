package com.example.quran.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import com.example.quran.FlowTest
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.home.HomeContent
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.navigation.parseStartRoute
import com.example.quran.feature.home.slides.arrowTag
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The home as a reader meets it (Project_Manag/Docs/Design/Home/linker_Home.md): the app opens on it, the corner button leads to the page of all features and the pill back, a slide
 * brings what the reader chose for that direction (by a finger or by a tap on the arrow at its edge), the home teaches until a finger has slid it once, and the choices are made and kept on the pages of the settings. A clock that stands still
 * gives the same date on every machine.
 */
@OptIn(ExperimentalTestApi::class)
class HomeFlowTest : FlowTest() {
    // Friday 9 October 2026 at 12:30 UTC: 28 Rabi' al-Thani 1448 by Umm al-Qura.
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSeconds })

    private fun storeWith(home: HomeSettings) = newStore().also { runBlocking { it.home.save(home) } }

    private val seen = HomeSettings(hintSeen = true)

    @Test
    fun theAppOpensOnTheHomeWithTheDayAndTheLineThatAsksForAPlace() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        // The figure, the month and the year are one date for a screen reader: the day is told in one sentence.
        assertDescribed("28 Rabi' al-Thani 1448, Friday, 9 October")
        assertShown("Choose a place for the prayer times")
        assertDescribed("All features")
    }

    @Test
    fun theCornerButtonLeadsToAllFeaturesAndTheHomePillBringsTheReaderBack() = runApp(storeWith(seen), ready = "All features", startRoutes = null) {
        onNodeWithContentDescription("All features").performClick()
        assertShown("All surahs")
        assertShown("Home")

        onNodeWithText("Home").performClick()

        assertDescribed("All features")
        assertMissing("All surahs")
    }

    @Test
    fun aSlideRightBringsTheQuranAndAnOverviewThatIsOnNoSlideIsNotThere() {
        runApp(storeWith(seen), ready = "All features", startRoutes = null) {
            onRoot().performTouchInput { swipeRight() }
            assertShown("Recent places".takeIf { false } ?: "Start reading")
        }
        // With nothing on the right the finger moves and the home stays as it is.
        runApp(storeWith(seen.assign(FingerDirection.Right, HomeContent.Nothing)), ready = "All features", startRoutes = null) {
            onRoot().performTouchInput { swipeRight() }
            waitForIdle()
            assertMissing("Start reading")
        }
    }

    @Test
    fun aSlideUpBringsWhatTheReaderPutThere() = runApp(storeWith(seen.assign(FingerDirection.Up, HomeContent.Yours)), ready = "All features", startRoutes = null) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("What you saved and wrote")
        assertShown("Saved ayat")
    }

    // Every way an overview comes in has the opposite swipe that takes it back (owner, 2026-11-01: left, and then right again, must come home). The swipes run from edge to edge, so they start on the
    // dim area around the overview, and each one must leave a bare home for the next slide.
    @Test
    fun theOppositeSwipeTakesAnOverviewBackHomeInAllFourDirections() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        for (way in homeWays()) {
            onRoot().performTouchInput { way.out(this) }
            assertShown(way.marker)
            onRoot().performTouchInput { way.back(this) }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(way.marker).isEmpty() }
        }
        assertMissing("All surahs")
    }

    // The swipe back works from the overview itself too: a panel takes any horizontal drag, and the content of a sheet scrolls first and gives the sheet what it cannot use.
    @Test
    fun aSwipeBackThatStartsOnTheOverviewItselfTakesItBackToo() = runApp(storeWith(seen), ready = "All features", startRoutes = null) {
        onRoot().performTouchInput { swipeRight() }
        assertShown("Start reading")
        onRoot().performTouchInput { swipeLeft(startX = width * 0.6f, endX = width * 0.05f) }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Start reading").isEmpty() }

        onRoot().performTouchInput { swipeUp() }
        assertShown("Prayer times")
        onRoot().performTouchInput { swipeDown(startY = height * 0.78f, endY = bottom) }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Prayer times").isEmpty() }
    }

    // The button in the head of a view leads to the full page of that view, the same button in the same place in every view that has a page. Back (the pill of the menu on the page of all
    // features) lands on the view the reader left, which the opposite swipe then takes back to the home.
    @Test
    fun theButtonInTheHeaderOfAViewOpensItsFullPageAndTheWayBackLandsOnTheView() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        for (view in homeWays()) {
            onRoot().performTouchInput { view.out(this) }
            assertShown(view.marker)
            assertEquals(1, onAllNodesWithContentDescription("Open in full screen").size, "${view.marker} has one button in its head")
            onNodeWithContentDescription("Open in full screen").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").isEmpty() }
            // The page of all features leads home by its own pill, the other pages by Back.
            if (view.marker == "All features") onNodeWithText("Home").performClick() else onNodeWithContentDescription("Back").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").size == 1 }
            assertShown(view.marker)
            onRoot().performTouchInput { view.back(this) }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(view.marker).isEmpty() }
        }
    }

    // Yours shows all four doors itself and each door is a page of its own, so its head has no button.
    @Test
    fun aViewWithoutAFullPageHasNoButton() = runApp(storeWith(seen.assign(FingerDirection.Up, HomeContent.Yours)), ready = "All features", startRoutes = null) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("What you saved and wrote")
        assertNotDescribed("Open in full screen")
    }

    // An open overview never starts a new slide of the home under it: a swipe down over the open sheet used to bring the page of all features (the slide down) instead of taking the sheet back.
    @Test
    fun aSwipeDownOverTheOpenPrayerSheetTakesItBackAndOpensNothingElse() = runApp(storeWith(seen), ready = "All features", startRoutes = null) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("Prayer times")
        onRoot().performTouchInput { swipeDown() }
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Prayer times").isEmpty() }
        assertMissing("All surahs")
        assertDescribed("All features")
    }

    // The duas are a choice of the slides only where the build holds a duas file (made-up rows): the page of the choice lists them then, and a build without the file does not.
    private val duasFile = """{"version":2,"categories":[{"id":"essentials","title":"Made up topic"}],"duas":[{"id":"one","category":"essentials","title":"Made up one","quran":["2:5-6"]}]}"""

    @Test
    fun theDuasAreOfferedAsAChoiceOnlyWhereTheBuildHoldsThem() {
        for ((file, offered) in listOf(duasFile to true, null to false)) {
            runApp(newStore(), ready = "About", startRoutes = parseStartRoute("settings:topics"), duasFile = file) {
                onNodeWithText("Stillwater · 4 slides").performClick()
                onNodeWithText("Slide up").performClick()
                assertShown("Nothing")
                assertEquals(offered, onAllNodesWithText("Duas").isNotEmpty(), "the duas on the choice page of a build ${if (file == null) "without" else "with"} the file")
            }
        }
    }

    // A reader who put the duas on a slide gets their categories over the home, a category opens its duas, and the button in the head opens the whole section. Back lands on the view each time.
    @Test
    fun aSlideOnTheDuasBringsTheirCategoriesAndTheWayIntoTheSection() = runApp(storeWith(seen.assign(FingerDirection.Up, HomeContent.Duas)), ready = "All features", startRoutes = null, duasFile = duasFile) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("Made up topic")
        onNodeWithText("Made up topic").performClick()
        assertShown("Made up one")
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").size == 1 }
        assertShown("Made up topic")

        onNodeWithContentDescription("Open in full screen").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").isEmpty() }
        assertShown("Made up topic")
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").size == 1 }
        assertShown("Made up topic")
    }

    @Test
    fun theHomeTeachesEveryStartUntilAFingerHasSlidItAndThenRemembersIt() {
        val store = newStore()
        val hint = "Slide up for prayer times, right for all surahs"
        // The names under the arrows at the edges are for the eye; the sentence is what a screen reader is told. Looking is not learning, so it comes again on the next start.
        runApp(store, ready = "All features", startRoutes = null) { assertDescribed(hint) }
        runApp(store, ready = "All features", startRoutes = null) {
            assertDescribed(hint)
            onNodeWithTag(arrowTag(FingerDirection.Right), useUnmergedTree = true).assertExists()
            onRoot().performTouchInput { swipeRight() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.hintSeen }
        }
        // Once slid there is nothing left to learn, so the arrows are gone with the hand (owner, 2026-12-11).
        runApp(store, ready = "All features", startRoutes = null) {
            assertNotDescribed(hint)
            onNodeWithTag(arrowTag(FingerDirection.Right), useUnmergedTree = true).assertDoesNotExist()
        }
    }

    // The teaching gives way to the first touch, before it is even a slide, and a touch is no learning: it only ends this start's teaching.
    @Test
    fun aTouchThatIsNoSlideEndsTheTeachingOfThisStartAndTheNextStartTeachesAgain() {
        val store = newStore()
        val hint = "Slide up for prayer times, right for all surahs"
        runApp(store, ready = "All features", startRoutes = null) {
            assertDescribed(hint)
            onRoot().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription(hint).isEmpty() }
            assertEquals(false, runBlocking { store.home.load() }.hintSeen)
        }
        runApp(store, ready = "All features", startRoutes = null) { assertDescribed(hint) }
    }

    // The switch of the settings says it the other way round to what is saved ("the home has done teaching"): on for a new reader, off for one who has slid, and on again teaches again.
    @Test
    fun theTeachingCanBeSwitchedOffAndOnInTheSettings() {
        val store = newStore()
        runApp(store, ready = "About", startRoutes = parseStartRoute("settings:topics")) {
            onNodeWithText("Stillwater · 4 slides").performClick()
            onNodeWithText("Show how to slide").performScrollTo().assertIsOn().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.hintSeen }
            onNodeWithText("Show how to slide").assertIsOff().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { !runBlocking { store.home.load() }.hintSeen }
        }
    }

    // The arrows of a reader who has slid are there only when the switch keeps them.
    private val kept = seen.copy(showArrows = true)

    @Test
    fun aTapOnAnArrowAtAnEdgeBringsWhatTheSlideBrings() {
        runApp(storeWith(kept), ready = "All features", startRoutes = null) {
            // The arrows are no node for a screen reader, so a test finds them by their tag.
            onNodeWithTag(arrowTag(FingerDirection.Right), useUnmergedTree = true).performClick()
            assertShown("Start reading")
        }
        // Down brings all features, and it is a view over the home like the others, not the page: the page has the pill that leads back home.
        runApp(storeWith(kept), ready = "All features", startRoutes = null) {
            onNodeWithTag(arrowTag(FingerDirection.Down), useUnmergedTree = true).performClick()
            assertShown("All features")
            assertMissing("Home")
        }
    }

    // The arrow takes a tap and lies over the surface the home is slid on, so a finger that comes down on it and goes on must still be the slide of the home.
    @Test
    fun aSlideThatStartsOnAnArrowStillSlidesTheHome() = runApp(storeWith(kept), ready = "All features", startRoutes = null) {
        onNodeWithTag(arrowTag(FingerDirection.Right), useUnmergedTree = true).performTouchInput {
            down(center)
            // A finger moves in many small steps, not in one jump.
            repeat(12) { moveBy(Offset(width.toFloat(), 0f)) }
            up()
        }
        assertShown("Start reading")
    }

    @Test
    fun theSettingsSayWhatTheHomeIsAndTheChoicesAreKept() {
        val store = newStore()
        runApp(store, ready = "About", startRoutes = parseStartRoute("settings:topics")) {
            assertShown("Stillwater · 4 slides")
            onNodeWithText("Stillwater · 4 slides").performClick()
            assertShown("Slide up")

            // The Quran is on the right; putting it up swaps the two, and the page of the slide says so.
            onNodeWithText("Slide up").performClick()
            assertShown("Now on slide right. The two swap places")
            onNodeWithText("All surahs").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.up == HomeContent.Quran }
            assertEquals(HomeContent.Prayer, runBlocking { store.home.load() }.right)

            onNodeWithContentDescription("Back").performClick()
            onNodeWithText("Stillwater").performClick()
            // The page is the home with a sheet of choices over it: the pictures are the cards of its Scene tab.
            onNodeWithText("Scene").performClick()
            onNodeWithText("Moon of the month").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.picture == ScenePicture.Moon }
        }
    }

    // The lake follows the light of the hour, so its Light tab offers the light and, with the sun and the moon, the place they stand in; a fixed light has no sun, so no place is offered then.
    // The page is the home with a sheet over it, which has no title text: its grip, "Choices", is what shows that it is there.
    @Test
    fun theLightAndThePlaceOfTheSunAreChosenOnThePicturePage() {
        val store = newStore()
        runApp(store, ready = "Choices", startRoutes = parseStartRoute("settings:home:picture")) {
            onNodeWithText("Light").performClick()
            onNodeWithText("In front of it").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.bodyPlace == BodyPlace.InFront }
            onNodeWithText("Fixed light").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.light == SceneLight.Fixed }
            assertMissing("In front of it")
        }
    }

    @Test
    fun fullScreenUsesTheChosenMotionAndDoesNotSaveThePreviewTime() {
        val store = storeWith(seen)
        runApp(store, ready = "Choices", startRoutes = parseStartRoute("settings:home:picture")) {
            assertShown("Presets")
            assertShown("Lake breeze")
            assertMissing("Explore Stillwater")
            assertMissing("A mountain lake in a gentle breeze")
            onNodeWithText("Motion").performClick()
            onNodeWithText("Snow").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.movement == SceneMovement.Snow }
            val saved = runBlocking { store.home.load() }
            onNodeWithContentDescription("Full-screen preview").performClick()
            assertDescribed("Close preview")
            assertMissing("Choices")
            assertShown("Sample time")
            onNodeWithContentDescription("Preview time").performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
            systemBack()
            assertDescribed("Choices")
            assertShown("Snow")
            assertEquals(saved, runBlocking { store.home.load() })
        }
    }

    @Test
    fun fullScreenAlsoOpensOnAStaticSceneWithoutTimeOrPlaybackControls() {
        val store = storeWith(seen.withPicture(ScenePicture.Moon))
        runApp(store, ready = "Choices", startRoutes = parseStartRoute("settings:home:picture")) {
            onNodeWithContentDescription("Full-screen preview").performClick()
            assertDescribed("Close preview")
            assertNotDescribed("Pause preview")
            assertNotDescribed("Preview time")
            onNodeWithContentDescription("Close preview").performClick()
            assertDescribed("Choices")
        }
    }

    @Test
    fun theChosenPictureIsNamedOnTheHomePageAndInTheSettingsRow() {
        val store = newStore()
        runApp(store, ready = "About", startRoutes = parseStartRoute("settings:topics")) {
            onNodeWithText("Stillwater · 4 slides").performClick()
            onNodeWithText("Stillwater").performClick()
            // The picture page is drawn by the same code as the home, and so is every card of its sheet, so this also draws the sky of the hour once.
            onNodeWithText("Scene").performClick()
            onNodeWithText("Quiet page").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.picture == ScenePicture.Quiet }
            // The Home page names the choice with its line, and the settings row of the topics page says it with the number of slides.
            onNodeWithContentDescription("Back").performClick()
            assertShown("No picture, only the day")
            onNodeWithContentDescription("Back").performClick()
            assertShown("Quiet page · 4 slides")
        }
    }
}
