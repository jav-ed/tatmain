package com.example.quran.core.design.scene

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.painted.paintedBehindWords
import com.example.quran.core.design.scene.time.SceneInk
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.scene.web.behindDate
import com.example.quran.core.design.scene.web.behindPrayerLine
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.time.SkyTone
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.ScenePicture

/**
 * What the lines of the home are written in, which depends on the picture behind them: [ink] and [inkQuiet] are the text colors that stay readable on it and [background] is what shows
 * under the picture. [barsDark] is whether the picture is dark behind the system bars, so their icons can follow it (null when the picture is the theme's own page and the theme already says it).
 * No veil is laid under the words: a website background has a dark sky behind the date and its own shade under the prayer line ([PlacePicture]); a painting calms itself behind the date and the prayer line (its shader's `home`, tuned to each painting by its designer, whose text contrast was
 * measured with it).
 */
internal class SceneLook(val ink: Color, val inkQuiet: Color, val background: Color, val barsDark: Boolean?)

/**
 * The sky a picture is drawn in. The picture "Moon of the month" is always the night (its tone, for the ink; its painting still takes the hour, which turns its stars); the other pictures take the
 * light the reader chose: the fixed light is a bright day sky whatever the hour is, sun and moon the sky of the [live] moment (the quiet page draws no sky and ignores it).
 */
internal fun shownSky(scene: Scene, live: SkyMoment): SkyMoment = when {
    scene.picture == ScenePicture.Moon -> live.withTone(SkyTone.Night)
    scene.light == SceneLight.Fixed -> SkyMoment.Fixed
    else -> live
}

/**
 * The look of the home for the starting [picture] under the [sky] it is drawn in. A painting brings its own ink, chosen again for each sky ([SceneInk]); the quiet page uses the theme's
 * text colors. When the ink changes while the home is open (the sky has gone through the hour where the other ink reads better) it changes at the pace of the sky, so the words are never
 * left in the colors of a sky that has gone. [wordsBottom] is where the date ends as laid out, a share of the height, 0 when there are no words (a preview) or before they are laid out.
 * [atOnce] is for a picture that is shown because the reader chose it (the page that chooses the picture, its small cards): a change of the sky or of the choice is then answered in the
 * same frame, and only the home, where the clock moves the sky, takes its time.
 */
@Composable
internal fun sceneLook(picture: ScenePicture, sky: SkyMoment, wordsBottom: Float, atOnce: Boolean = false): SceneLook {
    if (picture.usesTheme) {
        val theme = QuranTheme.colors
        return SceneLook(theme.text, theme.textSecondary, theme.background, barsDark = null)
    }
    val tone = sky.tone
    // A website background and the plain sky keep their own light: what stands behind the words was measured once ([behindDate]); a painting's changes with the hour.
    val behind = behindWords(picture, tone)
    // The finder tries both inks over the whole day of the sky, so it runs when the sky changes (once a minute) or the date ends somewhere else, not at every frame.
    val chosen = remember(behind, wordsBottom) { SceneInk.choose({ behind.first }, behind.second, wordsBottom) }
    check(chosen.topVeil == 0f && chosen.bottomVeil == 0f) { "The home lays no veil over ${picture.name}, yet the ink for ${behind.first} asks for one (top ${chosen.topVeil}, bottom ${chosen.bottomVeil}): what the app thinks stands behind the words no longer matches what is drawn there" }
    // The clock moves the sky slowly, so the ink follows it at that pace. A change the reader makes is answered at once: two seconds of the old ink over the new picture look like a
    // screen that has not understood the tap (owner, 2026-11-06).
    val colorSpec: FiniteAnimationSpec<Color> = if (atOnce) snap() else motionSpec(Motion.SKY_MILLIS)
    val ink by animateColorAsState(chosen.ink, colorSpec)
    val inkQuiet by animateColorAsState(chosen.inkQuiet, colorSpec)
    return SceneLook(ink, inkQuiet, behind.first, barsDark = chosen.isLight)
}

/** What stands behind the date and behind the prayer line of the home on [picture] under [tone]. */
internal fun behindWords(picture: ScenePicture, tone: SkyTone): Pair<Color, Color> {
    val place = picture.place
    return when {
        place != null -> place.behindDate() to place.behindPrayerLine()
        picture == ScenePicture.PlainSky -> Dusk.sky to Dusk.lake
        else -> paintedBehindWords(tone) to paintedBehindWords(tone)
    }
}
