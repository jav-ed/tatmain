package com.example.quran.core.design.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.scene.painted.PaintedPicture
import com.example.quran.core.design.scene.time.SkyMoment
import com.example.quran.core.design.scene.web.PlacePicture
import com.example.quran.core.design.scene.web.PlainSkyLook
import com.example.quran.core.scene.Scene
import com.example.quran.core.scene.ScenePicture

/**
 * The starting picture itself (Project_Manag/Docs/Design/Home/backdrop_Layers.md): a painted landscape, whose shader draws its sky, its light in the hour of the [sky] it is drawn in
 * ([shownSky]) and its own breeze and weather on its own clock, a background of the website under its own scene shader ([PlacePicture]), the plain sky, or the quiet page of the theme. Nothing moves unless the scene has a movement and [animate] is true (the small pictures of
 * the choices are drawn still). A painting calms itself behind the date and the prayer line, so the app lays no veil of its own over it. A [card] is one of the small pictures of the
 * choices: a painted landscape shows one still frame of its shader there. [behindText] is for a page of words under a veil: a website
 * background leaves out the shade under the home's prayer line, and the scene is drawn at half the pace, because every picture of it draws the page of words again.
 */
@Composable
internal fun SceneBackdrop(scene: Scene, sky: SkyMoment, moon: MoonShape, animate: Boolean = true, modifier: Modifier = Modifier, card: Boolean = false, behindText: Boolean = false) {
    Box(modifier.fillMaxSize()) {
        val picture = scene.picture
        WithAtmosphere(scene, card) {
            when {
                picture.painted != null -> PaintedPicture(picture.painted, sky.paintedHour, moon, scene.movement, animate && scene.moves, card, behindText)
                picture.place != null -> PlacePicture(picture.place, animate && scene.moves, card, behindText)
                picture == ScenePicture.PlainSky -> PlainSkyLook()
                else -> QuietLook()
            }
        }
    }
}
