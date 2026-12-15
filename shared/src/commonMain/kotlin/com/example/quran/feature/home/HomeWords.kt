package com.example.quran.feature.home

import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.model.PageNames

/** The words of the home that are ours (the names of things come from the features). The actions are what a screen reader offers in place of the slides. */
object HomeWords {
    const val CHANGE_BACKGROUND = "Change background"

    const val ALL_FEATURES = "All features"
    const val CLOSE = "Close"
    const val PRAYER_TIMES = "Prayer times"
    const val CALENDAR = "Calendar"

    /** The row under the card in the view the slide of the surahs brings. Its head already says "All surahs", so the row says what is done on that page. */
    const val SURAHS_DOOR = "Find a surah"
    const val SURAHS_DOOR_LINE = "By name, juz or page"
    const val YOURS = "Yours"
    const val DUAS = "Duas"

    /** What the one line at the bottom of the home says when the prayer times cannot tell the next prayer yet; it opens the prayer overview, which says what is missing. */
    const val PRAYER_TIMES_UNSET = "Choose a place for the prayer times"

    /** The name of a content for a screen reader's action and for a title. */
    fun nameOf(content: HomeContent): String = when (content) {
        HomeContent.Prayer -> PRAYER_TIMES
        HomeContent.Quran -> PageNames.ALL_SURAHS
        HomeContent.Calendar -> CALENDAR
        HomeContent.Yours -> YOURS
        HomeContent.Duas -> DUAS
        HomeContent.AllFeatures -> ALL_FEATURES
        HomeContent.Nothing -> error("Nothing is not shown anywhere, so it has no name on the home")
    }

    // What a content is called inside the hint sentence ("for prayer times").
    private fun inSentence(content: HomeContent): String = when (content) {
        HomeContent.Prayer -> "prayer times"
        HomeContent.Quran -> "all surahs"
        HomeContent.Calendar -> "the calendar"
        HomeContent.Yours -> "what is yours"
        HomeContent.Duas -> "duas"
        HomeContent.AllFeatures -> "all features"
        HomeContent.Nothing -> error("Nothing has no place in the hint")
    }

    /** The way of the finger in a word, for a sentence ("slides up on the home"). */
    fun wayOf(direction: FingerDirection): String = when (direction) {
        FingerDirection.Up -> "up"
        FingerDirection.Right -> "right"
        FingerDirection.Left -> "left"
        FingerDirection.Down -> "down"
    }

    /** What the hand says while it shows one slide ("Slide up for prayer times"). */
    fun slideSentence(direction: FingerDirection, content: HomeContent): String = "Slide ${wayOf(direction)} for ${inSentence(content)}"

    /**
     * The sentence of the hint on the first start, from what the directions bring ("Slide up for prayer times, right for all surahs"): the first two directions that bring something,
     * up and right first, as the owner named them. Null when no direction brings anything, so there is nothing to hint at.
     */
    fun hintOf(settings: HomeSettings): String? {
        val shown = listOf(FingerDirection.Up, FingerDirection.Right, FingerDirection.Left, FingerDirection.Down).filter { settings.contentOf(it) != HomeContent.Nothing }.take(2)
        if (shown.isEmpty()) return null
        val first = slideSentence(shown[0], settings.contentOf(shown[0]))
        return if (shown.size == 1) first else "$first, ${wayOf(shown[1])} for ${inSentence(settings.contentOf(shown[1]))}"
    }

    /** What a content shows, in a line, for the page where the reader chooses it. */
    fun describe(content: HomeContent): String = when (content) {
        HomeContent.Prayer -> "The next prayer, the arc and the six times"
        HomeContent.Quran -> "Continue reading, all the surahs, recent places"
        HomeContent.Calendar -> "The month and the days that matter"
        HomeContent.Yours -> "Saved ayat, notes, collections and your goal"
        HomeContent.Duas -> "The duas, by category"
        HomeContent.AllFeatures -> "Every feature in one list"
        HomeContent.Nothing -> "The slide does nothing and the home stays quiet"
    }

    /** The line of the row in the settings: the picture and how many directions bring something ("Dunes by the hour · 3 slides"). */
    fun summaryOf(settings: HomeSettings): String {
        val count = settings.slideCount
        val slides = when (count) {
            0 -> "no slides"
            1 -> "1 slide"
            else -> "$count slides"
        }
        return "${settings.picture.label} · $slides"
    }
}
