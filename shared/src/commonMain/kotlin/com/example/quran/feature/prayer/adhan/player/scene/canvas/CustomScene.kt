package com.example.quran.feature.prayer.adhan.player.scene.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.scene.SceneBackdrop
import com.example.quran.core.design.scene.landDropUnder
import com.example.quran.core.design.scene.sceneLook
import com.example.quran.core.design.scene.shownSky
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.home.HomeSettings

/** Preserve the Home renderer and its horizon. All controls use the same contrast treatment over it. */
@Composable
internal fun CustomScene(choices: HomeSettings, sky: SkyMoment, moon: MoonShape, running: Boolean) {
    val scene = choices.sceneShown(systemStill = LocalSystemReducesMotion.current)
    val shown = shownSky(scene, sky)
    val look = sceneLook(choices.picture, shown, WORDS_BOTTOM, true)
    Box(Modifier.fillMaxSize().background(look.background)) {
        SceneBackdrop(scene, shown, moon, look, WORDS_BOTTOM, animate = running, preservePhase = true, settleBreeze = true, landDrop = choices.picture.landDropUnder(PHRASE_BOTTOM), bodiesUnder = PHRASE_BOTTOM)
    }
}

private const val WORDS_BOTTOM = 0.26f
private const val PHRASE_BOTTOM = 0.60f
