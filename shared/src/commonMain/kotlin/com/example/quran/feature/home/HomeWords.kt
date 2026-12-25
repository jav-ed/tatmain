package com.example.quran.feature.home

import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.SharedPagesText

/** Which sentence of the home belongs to a choice of the reader. The sentences are in words/en/home.json. The actions are what a screen reader offers in place of the slides. */
object HomeWords {
    /** The name of a content for a screen reader's action and for a title. */
    fun nameOf(content: HomeContent): String = when (content) {
        HomeContent.Calendar -> SharedPagesText.calendar
        HomeContent.Nothing -> error("Nothing is not shown anywhere, so it has no name on the home")
        else -> content.label
    }

    // What a content is called inside the hint sentence ("for prayer times").
    private fun inSentence(content: HomeContent): String = when (content) {
        HomeContent.Prayer -> HomeText.forPrayer
        HomeContent.Quran -> HomeText.forQuran
        HomeContent.Calendar -> HomeText.forCalendar
        HomeContent.Yours -> HomeText.forYours
        HomeContent.Duas -> HomeText.forDuas
        HomeContent.AllFeatures -> HomeText.forAll
        HomeContent.Nothing -> error("Nothing has no place in the hint")
    }

    /** The way of the finger in a word, for a sentence ("slides up on the home"). */
    fun wayOf(direction: FingerDirection): String = when (direction) {
        FingerDirection.Up -> HomeText.up
        FingerDirection.Right -> HomeText.right
        FingerDirection.Left -> HomeText.left
        FingerDirection.Down -> HomeText.down
    }

    /** What the hand says while it shows one slide ("Slide up for prayer times"). */
    fun slideSentence(direction: FingerDirection, content: HomeContent): String = HomeText.slideFor(wayOf(direction), inSentence(content))

    /**
     * The sentence of the hint on the first start, from what the directions bring ("Slide up for prayer times, right for all surahs"): the first two directions that bring something,
     * up and right first, as the owner named them. Null when no direction brings anything, so there is nothing to hint at.
     */
    fun hintOf(settings: HomeSettings): String? {
        val shown = listOf(FingerDirection.Up, FingerDirection.Right, FingerDirection.Left, FingerDirection.Down).filter { settings.contentOf(it) != HomeContent.Nothing }.take(2)
        if (shown.isEmpty()) return null
        if (shown.size == 1) return slideSentence(shown[0], settings.contentOf(shown[0]))
        return HomeText.slideForTwo(wayOf(shown[0]), inSentence(settings.contentOf(shown[0])), wayOf(shown[1]), inSentence(settings.contentOf(shown[1])))
    }

    /** What a content shows, in a line, for the page where the reader chooses it. */
    fun describe(content: HomeContent): String = when (content) {
        HomeContent.Prayer -> HomeText.aboutPrayer
        HomeContent.Quran -> HomeText.aboutQuran
        HomeContent.Calendar -> HomeText.aboutCalendar
        HomeContent.Yours -> HomeText.aboutYours
        HomeContent.Duas -> HomeText.aboutDuas
        HomeContent.AllFeatures -> HomeText.aboutAll
        HomeContent.Nothing -> HomeText.aboutNothing
    }

    /** The line of the row in the settings: the picture and how many directions bring something ("Dunes by the hour · 3 slides"). */
    fun summaryOf(settings: HomeSettings): String = HomeText.summary(settings.picture.label, HomeText.slides(settings.slideCount))
}
