package com.example.quran.entries.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.SystemBarsFor
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.sceneLook
import com.example.quran.core.design.scene.landDropUnder
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.feature.prayer.adhan.AdhanScenery

/**
 * What the adhan screen stands on: the drawn scene of [choices] (the home's own, or the adhan's, AdhanLook.sceneOf) in [sky], with the ink the home would choose for it. One maker for the screen of
 * the call and for its live preview on the settings page, so the preview is the screen and not a stand-in. [atOnce] answers a choice in the same frame (the settings page), where the call lets the
 * ink follow the sky at its pace. The system bars follow the scene.
 */
@Composable
internal fun adhanScenery(choices: HomeSettings, sky: SkyMoment, moon: MoonShape, atOnce: Boolean = false): AdhanScenery {
    val scene = choices.sceneShown(systemStill = LocalSystemReducesMotion.current)
    val shown = shownSky(scene, sky)
    // The words of the screen stand in its top quarter: the ink and the veil are chosen for the sky down to there, and the sun and the moon keep clear of them.
    val look = sceneLook(choices.picture, shown, WORDS_BOTTOM, atOnce)
    look.barsDark?.let { SystemBarsFor(it) }
    return AdhanScenery(look.ink, look.inkQuiet, look.veil?.color) {
        Box(Modifier.fillMaxSize().background(look.background)) {
            // The phrase stands in the sky between the time and the land: the land and its subject are lowered under it, and the sun and the moon keep under it too.
            SceneBackdrop(scene, shown, moon, look, WORDS_BOTTOM, landDrop = choices.picture.landDropUnder(PHRASE_BOTTOM), bodiesUnder = PHRASE_BOTTOM)
        }
    }
}

// The share of the height where the prayer's name and time end on a phone with a normal text size.
private const val WORDS_BOTTOM = 0.26f

// The share of the height where the phrase called and its neighbours end on a phone with a normal text size, the meaning shown (AdhanScreen lifts them into the sky under the time).
private const val PHRASE_BOTTOM = 0.60f
