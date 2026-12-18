package com.example.quran.core.home

import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the reader chose for the home, without a screen: the owner's defaults, that no overview sits on two slides, and that choosing a content that is in use swaps the two directions. */
class HomeSettingsTest {
    private val defaults = HomeSettings()

    @Test
    fun theDefaultsAreTheOwnersReadingOfTheSlides() {
        assertEquals(HomeContent.Prayer, defaults.contentOf(FingerDirection.Up))
        assertEquals(HomeContent.Quran, defaults.contentOf(FingerDirection.Right))
        assertEquals(HomeContent.Calendar, defaults.contentOf(FingerDirection.Left))
        assertEquals(HomeContent.AllFeatures, defaults.contentOf(FingerDirection.Down))
        assertEquals(ScenePicture.Ebru, defaults.picture, "the marbling needs no download, so a new reader sees it at once")
        assertEquals(SceneMovement.Breeze, defaults.movement)
        assertTrue(defaults.showPrayerLine)
        assertEquals(false, defaults.showArrows, "the arrows are there while the home is learned, not for ever")
        assertEquals(false, defaults.hintSeen, "a new reader has the hint still to come")
        assertEquals(4, defaults.slideCount)
    }

    @Test
    fun aContentOnTwoDirectionsIsBrokenDataAndStops() {
        val message = assertFailsWith<IllegalArgumentException> { HomeSettings(up = HomeContent.Quran, right = HomeContent.Quran) }.message.orEmpty()
        assertTrue("Quran" in message && "up=Quran" in message, message)
    }

    @Test
    fun nothingMayBeOnAnyNumberOfDirections() {
        val quiet = HomeSettings(up = HomeContent.Nothing, right = HomeContent.Nothing, left = HomeContent.Nothing, down = HomeContent.Nothing)
        assertEquals(0, quiet.slideCount)
        assertEquals(2, defaults.assign(FingerDirection.Up, HomeContent.Nothing).assign(FingerDirection.Right, HomeContent.Nothing).slideCount)
    }

    @Test
    fun aDirectionThatHoldsNothingBringsNoViewAtAll() {
        // What the swipe views ask: a view for a way, or null so that the slide this way does nothing.
        assertEquals(HomeContent.Prayer, defaults.bringing(FingerDirection.Up))
        assertNull(defaults.assign(FingerDirection.Up, HomeContent.Nothing).bringing(FingerDirection.Up))
    }

    @Test
    fun choosingAFreeContentOnlyChangesThatDirection() {
        val changed = defaults.assign(FingerDirection.Left, HomeContent.Yours)
        assertEquals(HomeContent.Yours, changed.left)
        assertEquals(defaults.copy(left = HomeContent.Yours), changed)
    }

    @Test
    fun choosingAContentThatAnotherDirectionHasSwapsTheTwo() {
        // The Quran is on the right; putting it up sends the prayer times to the right, so every overview stays on exactly one slide.
        val swapped = defaults.assign(FingerDirection.Up, HomeContent.Quran)
        assertEquals(HomeContent.Quran, swapped.up)
        assertEquals(HomeContent.Prayer, swapped.right)
        assertEquals(HomeContent.Calendar, swapped.left)
        assertEquals(HomeContent.AllFeatures, swapped.down)
    }

    @Test
    fun choosingWhatTheDirectionAlreadyHasChangesNothing() {
        assertEquals(defaults, defaults.assign(FingerDirection.Down, HomeContent.AllFeatures))
    }

    @Test
    fun aDirectionThatHoldsNothingTakesTheContentOfAnotherAndLeavesNothingBehindToSwap() {
        val withHole = defaults.assign(FingerDirection.Down, HomeContent.Nothing)
        // Yours is on no direction, so no other one changes; and putting a used content on the hole swaps with the hole's Nothing.
        assertEquals(HomeContent.Nothing, withHole.down)
        val moved = withHole.assign(FingerDirection.Down, HomeContent.Prayer)
        assertEquals(HomeContent.Prayer, moved.down)
        assertEquals(HomeContent.Nothing, moved.up)
    }

    @Test
    fun theDirectionOfAContentIsNullWhenNoneBringsIt() {
        assertEquals(FingerDirection.Up, defaults.directionOf(HomeContent.Prayer))
        assertNull(defaults.directionOf(HomeContent.Yours))
        assertFailsWith<IllegalArgumentException> { defaults.directionOf(HomeContent.Nothing) }
    }

    @Test
    fun everyAssignmentKeepsTheRuleThatAContentSitsOnOneDirectionAtMost() {
        // Every content on every direction from every state of a few: the constructor would stop the run if a swap ever left a content twice.
        for (start in listOf(defaults, defaults.assign(FingerDirection.Up, HomeContent.Nothing), defaults.assign(FingerDirection.Left, HomeContent.Yours))) {
            for (direction in FingerDirection.entries) {
                for (content in HomeContent.entries) start.assign(direction, content)
            }
        }
    }

    // Choosing a picture keeps the light and brings the picture's own movement, as its finished look did (owner, 2026-12-18), so the settings never say something the picture cannot
    // draw (the constructor would stop the run).
    @Test
    fun aNewPictureKeepsTheLightAndBringsItsOwnMovement() {
        val olive = defaults.withPicture(ScenePicture.OliveTree).copy(light = SceneLight.Fixed)
        assertEquals(SceneMovement.Rain, olive.movement)
        // Ebru has no weather of its own, only its slow breeze.
        val ebru = olive.withPicture(ScenePicture.Ebru)
        assertEquals(SceneLight.Fixed to SceneMovement.Breeze, ebru.light to ebru.movement)
        val dunes = olive.copy(movement = SceneMovement.None).withPicture(ScenePicture.Dunes)
        assertEquals(SceneLight.Fixed to SceneMovement.Breeze, dunes.light to dunes.movement)
    }

    @Test
    fun theHomeDrawsNoMovementForAReaderWhoLetsNothingMoveOrAPhoneThatAsksForLessMotion() {
        val raining = defaults.withPicture(ScenePicture.Dunes).copy(movement = SceneMovement.Rain)
        assertEquals(SceneMovement.Rain, raining.sceneShown(systemStill = false).movement)
        assertEquals(SceneMovement.None, raining.sceneShown(systemStill = true).movement)
        assertEquals(SceneMovement.None, raining.copy(moving = false).sceneShown(systemStill = false).movement)
    }

    // The finished looks were folded into the pictures (owner, 2026-12-18): a picture is chosen with the movement its look had, and every picture can draw its own.
    @Test
    fun theStartingSceneIsTheDefaultAndEveryPictureIsChosenWithItsOwnMovement() {
        assertEquals(defaults.scene, STARTING_SCENE)
        assertEquals(SceneMovement.Rain, defaults.withPicture(ScenePicture.OliveTree).movement)
        assertEquals(SceneMovement.Breeze, defaults.withPicture(ScenePicture.Makkah).movement)
        assertEquals(SceneMovement.None, defaults.withPicture(ScenePicture.PlainSky).movement)
        ScenePicture.entries.forEach { assertEquals(it.ownMovement, defaults.withPicture(it).movement) }
    }
}
