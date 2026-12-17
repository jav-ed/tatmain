package com.example.quran.core.design.scene.time

import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.theme.contrastRatio
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.FINISHED_LOOKS
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.pictures.ground
import com.example.quran.core.design.scene.pictures.skyScene
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The text of the home stays readable at every minute of every day, over every picture that is drawn in the light and under the grey sky of rain and snow. The spots are those of the home's
 * layout as shares of the height of the screen: the button in the corner and the figure of the date need the 3 that WCAG asks of large text and icons, the month and the quiet line (drawn
 * in 90 % of the ink, and once more a little lower for a larger text size) and the prayer line over the land at the bottom need 4.5. A date that ends lower than the layout assumes (the
 * largest text size) has its foot checked as well, and then it may lie over the tree or the palms of the picture, which are checked too. The test measures the answer of the finder with its
 * own contrast, not with the numbers the finder searches with.
 */
class SceneInkTest {
    private class Spot(val share: Float, val floor: Double, val inkShare: Float)

    private val topSpots = listOf(
        Spot(0.06f, 3.0, 1f), Spot(0.19f, 3.0, 1f), Spot(0.23f, 3.0, 1f), Spot(0.27f, 3.0, 1f), Spot(0.30f, 4.5, 1f), Spot(0.335f, 4.5, 0.9f), Spot(0.37f, 4.5, 0.9f),
    )

    private fun check(name: String, behindAt: (Float) -> Color, ground: Color, wordsBottom: Float = 0f, subject: InkSubject? = null) {
        val ink = SceneInk.choose(behindAt, ground, wordsBottom, subject)
        val large = wordsBottom > topSpots.last().share
        val foot = if (large) listOf(Spot(wordsBottom, 4.5, 0.9f)) else emptyList()
        for (spot in topSpots + foot) {
            // Behind a spot lies the sky, and, once the date is large and the spot is where the subject begins, possibly the subject too.
            val backgrounds = listOfNotNull(behindAt(spot.share), subject?.takeIf { large && spot.share >= it.top }?.color)
            for (background in backgrounds) {
                val behind = mixed(background, ink.veil, ink.topVeil)
                val seen = contrastRatio(mixed(behind, ink.ink, spot.inkShare), behind)
                assertTrue(seen >= spot.floor, "$name: the text at ${spot.share} of the height has contrast $seen, it needs ${spot.floor} (veil ${ink.topVeil}, ink light: ${ink.isLight})")
            }
        }
        // The pill about the next prayer: its second tier, the time left, is in 90 % of the ink at the size of the small lines.
        val behindPill = mixed(ground, ink.veil, ink.bottomVeil)
        val bottom = contrastRatio(mixed(behindPill, ink.ink, 0.9f), behindPill)
        assertTrue(bottom >= 4.5, "$name: the second tier of the pill has contrast $bottom, it needs 4.5 (veil ${ink.bottomVeil}, ink light: ${ink.isLight})")
    }

    // What lies behind the words of a picture is the one it draws at that height, and the prayer line stands on its own ground.
    private fun checkPicture(name: String, picture: ScenePicture, tone: SkyTone, wordsBottom: Float = 0f) {
        val ground = picture.ground()
        check("$name, ${picture.name}", { share -> ground.behind(tone, share) }, ground.underPrayerLine(tone), wordsBottom, ground.subjectIn(tone))
    }

    private val drawnPictures = ScenePicture.entries.filter { it.followsLight }

    @Test
    fun theTextIsReadableAtEveryMinuteOfEveryDay() {
        for (picture in drawnPictures) {
            for ((name, day) in listOf("sample" to SAMPLE_DAY, "north" to NORTHERN_DAY, "past midnight" to DAY_PAST_MIDNIGHT)) {
                for (minute in 0 until 1440) checkPicture("$name, minute $minute", picture, momentAt(day, minute).tone)
            }
        }
    }

    @Test
    fun theFootOfADateThatEndsLowerIsReadableAtEveryMinute() {
        for (picture in drawnPictures) {
            for (minute in 0 until 1440) checkPicture("a date ending at 0.47, minute $minute", picture, momentAt(SAMPLE_DAY, minute).tone, wordsBottom = 0.47f)
        }
    }

    @Test
    fun stillwaterDateAndPlayerStayReadableUnderTheLakePalette() {
        val lake = FINISHED_LOOKS.first().scene
        val ground = lake.picture.ground()
        val horizon = lake.picture.skyScene().horizon
        val shares = listOf(.10f, .08f, .06f, .035f).map { horizon - it }
        for (movement in listOf(SceneMovement.Breeze, SceneMovement.Rain, SceneMovement.Snow)) {
            val scene = lake.copy(movement = movement)
            for (minute in 0 until 1440) {
                val tone = shownSky(scene, momentAt(SAMPLE_DAY, minute)).tone
                checkPicture("lake $movement, minute $minute", lake.picture, tone, wordsBottom = .47f)
                if (movement != SceneMovement.Breeze) continue
                val subject = ground.subjectIn(tone)
                val ink = SceneInk.chooseOver({ ground.behind(tone, it) }, shares, subject)
                for (share in shares) {
                    for (color in listOfNotNull(ground.behind(tone, share), subject?.color)) {
                        val behind = mixed(color, ink.veil, ink.topVeil)
                        val ratio = contrastRatio(mixed(behind, ink.ink, .9f), behind)
                        assertTrue(ratio >= 4.5, "Lake player contrast $ratio at minute $minute and height $share")
                    }
                }
            }
        }
    }

    // Rain and snow bring a grey sky of their own: the colors go out of it, so it has to be read again.
    @Test
    fun theTextIsReadableUnderTheGreySkyOfRainAndSnow() {
        for (picture in drawnPictures) {
            for (grayness in listOf(0.75f, 1f)) {
                for (minute in 0 until 1440 step 3) {
                    val tone = momentAt(SAMPLE_DAY, minute).tone.overcast(grayness)
                    checkPicture("grey $grayness, minute $minute", picture, tone)
                    checkPicture("grey $grayness, a date ending at 0.47, minute $minute", picture, tone, wordsBottom = 0.47f)
                }
            }
        }
    }

    @Test
    fun withoutAPlaceOnlyTheIllustrationsGetAPaintedSun() {
        val start = FINISHED_LOOKS.first().scene.still()
        for (picture in drawnPictures) {
            val scene = start.copy(picture = picture)
            val shown = shownSky(scene, SkyMoment.Unset)
            assertTrue((shown.lead(false)?.isSun == true) == picture.hasSky, "Unexpected sun on $picture without a place")
            checkPicture("no place", picture, shown.tone)
            checkPicture("no place, tall date", picture, shown.tone, wordsBottom = .47f)
        }
        assertTrue(SkyMoment.Unset.lead(false) == null)
        assertTrue(shownSky(start.copy(light = SceneLight.Fixed), SkyMoment.Unset).lead(false) == null)
    }

    // The head of the player stands on a band whose foot is just under the horizon (SceneBand): its lines lie in the tenth of the picture above the horizon, the surah's name and the quiet line
    // of where it is, both checked at the 4.5 of small text in the quiet ink, over the sky and over the subject where it rises behind them.
    @Test
    fun theHeadOfThePlayerIsReadableAtEveryMinuteOverEveryPictureWithASky() {
        for (picture in ScenePicture.entries.filter { it.hasSky }) {
            val scene = picture.skyScene()
            val shares = listOf(0.10f, 0.08f, 0.06f, 0.035f).map { scene.horizon - it }
            for (minute in 0 until 1440) {
                val tone = momentAt(SAMPLE_DAY, minute).tone
                val ink = SceneInk.chooseOver({ scene.ground.behind(tone, it) }, shares, scene.ground.subjectIn(tone))
                val subject = scene.ground.subjectIn(tone)
                for (share in shares) {
                    for (background in listOfNotNull(scene.ground.behind(tone, share), subject?.takeIf { share >= it.top }?.color)) {
                        val behind = mixed(background, ink.veil, ink.topVeil)
                        val seen = contrastRatio(mixed(behind, ink.ink, 0.9f), behind)
                        assertTrue(seen >= 4.5, "${picture.name}, minute $minute: the head at $share has contrast $seen (veil ${ink.topVeil}, ink light: ${ink.isLight})")
                    }
                }
            }
        }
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
