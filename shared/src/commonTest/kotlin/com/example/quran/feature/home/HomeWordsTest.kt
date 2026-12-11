package com.example.quran.feature.home

import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The words of the home that come from the reader's choices: the hint of the first start and the line of the settings row. */
class HomeWordsTest {
    private val defaults = HomeSettings()

    @Test
    fun theHintSaysTheFirstTwoSlidesInTheOwnersWords() {
        assertEquals("Slide up for prayer times, right for all surahs", HomeWords.hintOf(defaults))
    }

    @Test
    fun theHintFollowsTheChoicesAndSkipsADirectionThatBringsNothing() {
        val chosen = defaults.assign(FingerDirection.Up, HomeContent.Nothing).assign(FingerDirection.Right, HomeContent.Yours)
        assertEquals("Slide right for what is yours, left for the calendar", HomeWords.hintOf(chosen))
    }

    @Test
    fun theHintHasOneSlideWhenOnlyOneBringsSomethingAndNoneWhenNoneDoes() {
        val one = HomeSettings(up = HomeContent.Nothing, right = HomeContent.Nothing, left = HomeContent.Nothing, down = HomeContent.AllFeatures)
        assertEquals("Slide down for all features", HomeWords.hintOf(one))
        assertNull(HomeWords.hintOf(HomeSettings(up = HomeContent.Nothing, right = HomeContent.Nothing, left = HomeContent.Nothing, down = HomeContent.Nothing)))
    }

    @Test
    fun theSettingsRowNamesThePictureAndHowManySlidesThereAre() {
        assertEquals("Dunes by the hour · 4 slides", HomeWords.summaryOf(defaults))
        assertEquals("Dunes by the hour · 3 slides", HomeWords.summaryOf(defaults.assign(FingerDirection.Down, HomeContent.Nothing)))
        val one = HomeSettings(up = HomeContent.Prayer, right = HomeContent.Nothing, left = HomeContent.Nothing, down = HomeContent.Nothing)
        assertEquals("Dunes by the hour · 1 slide", HomeWords.summaryOf(one))
        assertEquals("Dunes by the hour · no slides", HomeWords.summaryOf(one.assign(FingerDirection.Up, HomeContent.Nothing)))
    }
}
