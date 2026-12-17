package com.example.quran.core.design.scene

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.pictures.PictureGround
import com.example.quran.core.design.scene.pictures.ground
import com.example.quran.core.design.scene.pictures.sky.lakeSky
import com.example.quran.core.design.scene.time.SAMPLE_SUNSET
import com.example.quran.core.design.scene.time.SceneInk
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.scene.time.illustratedSky
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.ScenePicture

/**
 * A veil under the words of the home: [color] laid over the picture, [top] strong under the date and [bottom] strong under the prayer line (0 is none, 1 is whole). The veil under the date
 * keeps its whole strength down to [reach], a share of the height, and fades out just below it.
 */
internal class SceneVeil(val color: Color, val top: Float, val bottom: Float, val reach: Float)

// The share of the height down to which the veil under the date holds its strength when the date ends above it, as in the layout of a phone with a normal text size.
private const val VEIL_REACH = 0.40f

/**
 * What the lines of the home are written in, which depends on the picture behind them: [ink] and [inkQuiet] are the text colors that stay readable on it, [veil] is what lifts them where the
 * picture alone cannot and [background] is what shows under the picture. [barsDark] is whether the picture is dark behind the system bars, so their icons can follow it (null when the
 * picture is the theme's own page and the theme already says it).
 */
internal class SceneLook(val ink: Color, val inkQuiet: Color, val background: Color, val barsDark: Boolean?, val veil: SceneVeil?)

// A fixed illustration only. The calendar, prayer times and hour controls still receive SkyMoment.Unset.
private val PAINTED_SUNSET = illustratedSky(SAMPLE_SUNSET)

/**
 * The sky a picture is drawn in. The picture "Moon of the month" is always the night (its tone, for the ink; its painting still takes the hour, which turns its stars); the other pictures take the light the reader chose: the fixed light is a bright day sky whatever the
 * hour is, and the other lights are the sky of the [live] moment (the paper pictures draw no sky and ignore it). Rain and snow bring a grey sky of their own over whichever it is.
 */
internal fun shownSky(scene: Scene, live: SkyMoment): SkyMoment {
    if (scene.picture == ScenePicture.Moon) return live.withTone(SkyTone.Night)
    val light = when {
        scene.light == SceneLight.Fixed -> SkyMoment.Fixed
        live === SkyMoment.Unset && scene.picture.hasSky -> PAINTED_SUNSET
        else -> live
    }
    val sky = if (scene.picture == ScenePicture.Stillwater) light.withTone(light.tone.lakeSky()) else light
    return if (scene.picture.followsLight) sky.overcast(scene.movement.overcast) else sky
}

/**
 * The look of the home for the starting [picture] under the [sky] it is drawn in. The pictures of the sky bring their own ink, chosen again for each sky ([SceneInk]); the pictures that live
 * on the theme's paper use the theme's text colors. When the ink changes while the home is open (the sky has gone through the hour where the other ink reads better) it changes at the pace
 * of the sky, so the words are never left in the colors of a sky that has gone. [wordsBottom] is where the date ends as laid out, a share of the height, 0 when there are no words (a preview)
 * or before they are laid out. [atOnce] is for a picture that is shown because the reader chose it (the page that chooses the picture, its small cards): a change of the sky or of the choice is
 * then answered in the same frame, and only the home, where the clock moves the sky, takes its time.
 */
@Composable
internal fun sceneLook(picture: ScenePicture, sky: SkyMoment, wordsBottom: Float, atOnce: Boolean = false): SceneLook {
    if (picture.usesTheme) return paperLook()
    val look = skyLook(picture.ground(), sky.tone, wordsBottom, atOnce)
    // A painted landscape calms itself behind the date and the prayer line (its shader's `home`, tuned to each painting by its designer, whose text
    // contrast was measured with it), so the app lays no veil of its own over it.
    return if (picture.painted == null) look else SceneLook(look.ink, look.inkQuiet, look.background, look.barsDark, veil = null)
}

@Composable
private fun paperLook(): SceneLook {
    val theme = QuranTheme.colors
    return SceneLook(theme.text, theme.textSecondary, theme.background, barsDark = null, veil = null)
}

@Composable
private fun skyLook(ground: PictureGround, tone: SkyTone, wordsBottom: Float, atOnce: Boolean): SceneLook {
    // The finder tries both inks over the whole day of the sky, so it runs when the sky changes (once a minute) or the date ends somewhere else, not at every frame.
    val chosen = remember(ground, tone, wordsBottom) { SceneInk.choose({ share -> ground.behind(tone, share) }, ground.underPrayerLine(tone), wordsBottom, ground.subjectIn(tone)) }
    // The clock moves the sky slowly, so the ink and the veil follow it at that pace. A change the reader makes is answered at once: two seconds of the old veil over the new picture look like a
    // screen that has not understood the tap (owner, 2026-11-06).
    val colorSpec: FiniteAnimationSpec<Color> = if (atOnce) snap() else motionSpec(Motion.SKY_MILLIS)
    val floatSpec: FiniteAnimationSpec<Float> = if (atOnce) snap() else motionSpec(Motion.SKY_MILLIS)
    val ink by animateColorAsState(chosen.ink, colorSpec)
    val inkQuiet by animateColorAsState(chosen.inkQuiet, colorSpec)
    val veilColor by animateColorAsState(chosen.veil, colorSpec)
    val top by animateFloatAsState(chosen.topVeil, floatSpec)
    val bottom by animateFloatAsState(chosen.bottomVeil, floatSpec)
    return SceneLook(ink, inkQuiet, tone.top, barsDark = chosen.isLight, veil = SceneVeil(veilColor, top, bottom, reach = if (wordsBottom > 0f) wordsBottom else VEIL_REACH))
}
