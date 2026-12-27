package com.example.quran.core.design.scene.time

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.theme.contrastRatio
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.scene.behindWords
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.painted.paintedBehindWords
import com.example.quran.core.design.scene.web.bandShade
import com.example.quran.core.design.scene.web.behindDate
import com.example.quran.core.scene.web.WebPlace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The text of the home stays readable at every minute of every day over the painted landscapes, which calm themselves behind the words (their shader's `home`), so the app lays no veil
 * of its own: the finder must find an ink that needs none. The spots are those of the home's layout as shares of the height of the screen: the button in the corner and the figure of the
 * date need the 3 that WCAG asks of large text and icons, the month and the quiet line (drawn in 90 % of the ink, and once more a little lower for a larger text size) and the prayer line
 * at the bottom need 4.5. A date that ends lower than the layout assumes (the largest text size) has its foot checked as well. The test measures the answer of the finder with its own
 * contrast, not with the numbers the finder searches with.
 */
class SceneInkTest {
    private class Spot(val share: Float, val floor: Double, val inkShare: Float)

    private val topSpots = listOf(
        Spot(0.06f, 3.0, 1f), Spot(0.19f, 3.0, 1f), Spot(0.23f, 3.0, 1f), Spot(0.27f, 3.0, 1f), Spot(0.30f, 4.5, 1f), Spot(0.335f, 4.5, 0.9f), Spot(0.37f, 4.5, 0.9f),
    )

    private fun check(name: String, behindAt: (Float) -> Color, ground: Color, wordsBottom: Float = 0f) {
        val ink = SceneInk.choose(behindAt, ground, wordsBottom)
        val large = wordsBottom > topSpots.last().share
        val foot = if (large) listOf(Spot(wordsBottom, 4.5, 0.9f)) else emptyList()
        for (spot in topSpots + foot) {
            val behind = mixed(behindAt(spot.share), ink.veil, ink.topVeil)
            val seen = contrastRatio(mixed(behind, ink.ink, spot.inkShare), behind)
            assertTrue(seen >= spot.floor, "$name: the text at ${spot.share} of the height has contrast $seen, it needs ${spot.floor} (veil ${ink.topVeil}, ink light: ${ink.isLight})")
        }
        // The pill about the next prayer: its second tier, the time left, is in 90 % of the ink at the size of the small lines.
        val behindPill = mixed(ground, ink.veil, ink.bottomVeil)
        val bottom = contrastRatio(mixed(behindPill, ink.ink, 0.9f), behindPill)
        assertTrue(bottom >= 4.5, "$name: the second tier of the pill has contrast $bottom, it needs 4.5 (veil ${ink.bottomVeil}, ink light: ${ink.isLight})")
    }

    // What lies behind the words of a painting is the same at every height (the shader caps it), and the prayer line stands on the same.
    private fun checkPainted(name: String, tone: SkyTone, wordsBottom: Float = 0f) {
        check(name, { paintedBehindWords(tone) }, paintedBehindWords(tone), wordsBottom)
        val ink = SceneInk.choose({ paintedBehindWords(tone) }, paintedBehindWords(tone), wordsBottom)
        assertEquals(0f, ink.topVeil + ink.bottomVeil, "$name: the home lays no veil over a painting, so its ink must need none")
    }

    @Test
    fun theTextIsReadableAllThroughEveryDay() {
        for ((name, day) in listOf("sample" to SAMPLE_DAY, "north" to NORTHERN_DAY, "past midnight" to DAY_PAST_MIDNIGHT)) {
            for (minute in 0 until 1440 step 5) {
                checkPainted("$name, minute $minute", momentAt(day, minute).tone)
                checkPainted("$name, a date ending at 0.47, minute $minute", momentAt(day, minute).tone, wordsBottom = 0.47f)
            }
        }
    }

    // A website background and the plain sky keep their own light: what stands behind the home's words was measured on each (PlaceInk), and the ink chosen over it must read
    // without a veil, as over a painting, with a short date and a tall one.
    @Test
    fun theWordsReadOnEveryWebsiteBackgroundAndThePlainSky() {
        val keepingTheirLight = ScenePicture.entries.filter { it.place != null || it == ScenePicture.PlainSky }
        assertEquals(10, keepingTheirLight.size)
        for (picture in keepingTheirLight) {
            val (date, line) = behindWords(picture, SkyTone.Night)
            for (bottom in listOf(0f, .47f)) {
                check("${picture.name}, date ending at $bottom", { date }, line, bottom)
                val ink = SceneInk.choose({ date }, line, bottom)
                assertEquals(0f, ink.topVeil + ink.bottomVeil, "${picture.name}: the home lays no veil over a website background, so its ink must need none")
            }
        }
    }

    @Test
    fun withoutAPlaceOrInTheFixedLightTheTextIsReadable() {
        val start = STARTING_SCENE.still()
        for (light in SceneLight.entries) {
            val shown = shownSky(start.copy(light = light), SkyMoment.Unset)
            checkPainted("no place, $light", shown.tone)
            checkPainted("no place, $light, tall date", shown.tone, wordsBottom = .47f)
        }
    }

    // The head of the player stands on a band of the top of the painting (SceneBand): its lines, the surah's name and the quiet line of where it is, are checked at the 4.5 of small
    // text in the quiet ink.
    @Test
    fun theHeadOfThePlayerIsReadableAtEveryMinute() {
        val shares = listOf(0.20f, 0.22f, 0.24f, 0.265f)
        for (minute in 0 until 1440 step 5) {
            val tone = momentAt(SAMPLE_DAY, minute).tone
            val ink = SceneInk.chooseOver({ paintedBehindWords(tone) }, shares)
            for (share in shares) {
                val behind = mixed(paintedBehindWords(tone), ink.veil, ink.topVeil)
                val seen = contrastRatio(mixed(behind, ink.ink, 0.9f), behind)
                assertTrue(seen >= 4.5, "minute $minute: the head at $share has contrast $seen (veil ${ink.topVeil}, ink light: ${ink.isLight})")
            }
        }
    }

    // The words of a band begin at the side, where Andalusia has its lit column: the picture is shaded there (bandShade). The marble is the brightest half percent measured behind the words (2026-12-24).
    @Test
    fun theWordsOfABandReadOnTheColumnOfAndalusia() {
        val marble = Color(0xFFE0A981)
        val sky = WebPlace.Andalusia.behindDate()
        val ink = SceneInk.chooseOver({ sky }, listOf(0.20f, 0.265f))
        fun contrastOn(behind: Color) = contrastRatio(mixed(behind, ink.ink, 0.9f), behind)
        assertTrue(contrastOn(marble) < 3.0, "the marble alone is too bright for the light ink, so this test checks something")
        val shaded = contrastOn(mixed(marble, sky, WebPlace.Andalusia.bandShade()))
        assertTrue(shaded >= 4.5, "the quiet ink has a contrast of $shaded on the shaded column, it needs 4.5")
    }

    @Test
    fun aBrightDayGetsDarkInkWithoutAVeilAndTheNightLightInk() {
        val noon = momentAt(SAMPLE_DAY, 728).tone
        val day = SceneInk.choose({ share -> noon.skyAt(share, SKY_ENDS) }, noon.nearLand, wordsBottom = 0f)
        assertTrue(!day.isLight && day.topVeil == 0f && day.bottomVeil == 0f, "the bright day needs dark ink and no veil")

        val midnight = momentAt(SAMPLE_DAY, 0).tone
        val night = SceneInk.choose({ share -> midnight.skyAt(share, SKY_ENDS) }, midnight.nearLand, wordsBottom = 0f)
        assertTrue(night.isLight && night.topVeil == 0f && night.bottomVeil == 0f, "the night needs light ink and no veil")
    }
}

// Where the sky of the picture ends in these cases, as a share of the height.
private const val SKY_ENDS = 0.64f
