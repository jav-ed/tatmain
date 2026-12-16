package com.example.quran.core.design.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.motion.canvas.rememberFrameSeconds
import com.example.quran.core.design.motion.panWithinFrame
import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.Scene
import com.example.quran.core.design.scene.light.BodyLayer
import com.example.quran.core.design.scene.light.BodyStyle
import com.example.quran.core.design.scene.light.LargeMoonLayer
import com.example.quran.core.design.scene.light.SkyLayer
import com.example.quran.core.design.scene.light.StarDust
import com.example.quran.core.design.scene.movement.CloudLayer
import com.example.quran.core.design.scene.light.HorizonLayer
import com.example.quran.core.design.scene.movement.MovementLayer
import com.example.quran.core.design.scene.movement.fireflyBrightness
import com.example.quran.core.design.scene.pictures.sky.DUNES_HORIZON
import com.example.quran.core.design.scene.pictures.sky.DunesLand
import com.example.quran.core.design.scene.pictures.whole.LatticePicture
import com.example.quran.core.design.scene.pictures.SkyScene
import com.example.quran.core.design.scene.pictures.whole.SundialPicture
import com.example.quran.core.design.scene.pictures.skyScene
import com.example.quran.core.design.scene.time.SkyMoment

/**
 * The starting picture itself, built of layers in a fixed order (Project_Manag/Docs/Design/Home/backdrop_Layers.md): the sky of the light, the sun or the moon on its path, the clouds, the
 * land of the picture, the sun or the moon again when the reader put it in front, whatever falls or drifts over the picture and, over all of it, the veil under the words ([SceneLook.veil]).
 * The [sky] is the one the picture is drawn in ([shownSky]); [scene] says which picture, light, place of the sun and movement. [wordsBottom] is where the date ends as laid out, a share of the
 * height (0 when there are no words, as in a preview): the sun, the moon, the clouds and everything that falls keep clear of it. Nothing moves unless the scene has a movement and [animate]
 * is true (the small pictures of the choices are drawn still): then one clock runs, at most 30 times a second, and only the layers that move read it (Q13). [barLift] is how far the lines at the
 * bottom stand above the foot while the player bar floats there: the veil under them rises by it. [foot] is how tall the lines at the bottom stand as the home lays them out (the trail of the
 * slide up and the pill on it, from the bottom of the screen): the veil under them holds its whole strength up to it. A preview has none (null) and a veil of its own height. [landDrop] lowers the
 * whole drawing of the picture by that share of the height, under the veil and what falls (the adhan screen, whose words stand in the middle: [landDropUnder]); the sky's top color fills the room it
 * leaves, from the background under the backdrop. [bodiesUnder] is where the sun and the moon (and the pool of light of the lattice) keep clear of on the screen, when that is lower than the date
 * (the adhan's phrase).
 */
@Composable
internal fun SceneBackdrop(scene: Scene, sky: SkyMoment, moon: MoonShape, look: SceneLook, wordsBottom: Float, animate: Boolean = true, barLift: Dp = 0.dp, foot: Dp? = null, modifier: Modifier = Modifier, landDrop: Float = 0f, bodiesUnder: Float = wordsBottom, preservePhase: Boolean = false, camera: SceneCamera = SceneCamera.Fixed, settleBreeze: Boolean = false) {
    val picture = scene.picture
    val time = rememberFrameSeconds(
        animate && picture.followsLight && scene.movement != SceneMovement.None, preservePhase,
        settleWhenIdle = settleBreeze && scene.movement == SceneMovement.Breeze,
    )
    Box(modifier.fillMaxSize()) {
        // The bodies are placed in the drawing, which is lowered: the line they keep under is lowered with it.
        Box(Modifier.fillMaxSize().graphicsLayer {
            panWithinFrame(horizontal = camera.horizontal(), vertical = camera.vertical())
            translationY += size.height * landDrop
        }) {
            when (picture) {
                ScenePicture.Dunes, ScenePicture.Stillwater, ScenePicture.Oasis, ScenePicture.Tree, ScenePicture.OliveTree, ScenePicture.Town, ScenePicture.Valley,
                ScenePicture.Coast, ScenePicture.Courtyard -> SkyPicture(picture.skyScene(), scene, sky, moon, wordsBottom, bodiesUnder - landDrop, time, camera)
                ScenePicture.Sundial -> SundialPicture(sky)
                ScenePicture.Lattice -> LatticePicture(sky, bodiesUnder - landDrop)
                ScenePicture.Moon -> MoonPicture(sky, moon, time, wordsBottom)
                ScenePicture.Grove -> GroveLook()
                ScenePicture.Pattern -> PatternLook()
                ScenePicture.Quiet -> QuietLook()
            }
        }
        if (picture.followsLight) MovementLayer(scene.movement, sky.tone, fireflyBrightness(scene.light == SceneLight.Fixed, sky.tone), wordsBottom, time)
        look.veil?.let { WordsVeil(it, barLift, foot) }
    }
}

// A picture with a sky, in the order of its layers: the sky down to its horizon, the sun or the moon of the hour (the one body that shows more, the sun when both show the same) behind the
// land or in front of it, the clouds between the sky and the land, and the land, which gets the time and the breeze.
@Composable
private fun SkyPicture(spec: SkyScene, scene: Scene, sky: SkyMoment, moon: MoonShape, wordsBottom: Float, bodiesUnder: Float, time: FloatState, camera: SceneCamera) {
    val inFront = scene.place == BodyPlace.InFront
    val body = sky.lead(inFront)
    val style = if (scene.light == SceneLight.LightOnly) BodyStyle.LightOnly else BodyStyle.Glow
    SkyLayer(sky, spec.horizon, time, wordsBottom, turning = scene.light == SceneLight.TurningSky,
        opaqueBelowHorizon = scene.picture == ScenePicture.Stillwater)
    if (!inFront) BodyLayer(body, sky.tone, moon, spec.path, style, inFront = false, bodiesUnder, time)
    // Rain and snow bring heavy clouds of their own, whatever else the reader chose.
    val clouds = scene.movement == SceneMovement.Clouds
    if (scene.movement.overcast > 0f) {
        CloudLayer(sky.tone, heavy = true, spec.horizon, wordsBottom, time)
    } else {
        HorizonLayer(sky.tone, time, maxOf(wordsBottom, bodiesUnder), spec.horizon, scene.picture, clouds)
    }
    spec.land(sky.tone, body, time, scene.movement == SceneMovement.Breeze, camera)
    if (inFront) BodyLayer(body, sky.tone, moon, spec.path, style, inFront = true, bodiesUnder, time)
}

// One large moon in the middle of the night sky and nothing else that competes with it: the moon of the picture is its own, whatever the hour is.
@Composable
private fun MoonPicture(sky: SkyMoment, moon: MoonShape, time: FloatState, clearance: Float) {
    SkyLayer(sky, DUNES_HORIZON, time, wordsBottom = clearance, turning = false)
    StarDust(clearance)
    LargeMoonLayer(sky.tone, moon)
    DunesLand(sky.tone, body = null)
}

// The veil is the color that is the opposite of the ink, as strong under the date as its words need down to where the date ends and gone before the center of the sun, and as strong under
// the foot of the home (the trail of the slide up and the pill about the next prayer on it) as the foot needs, up to the top of the foot. The ends are the same color with no strength so the blend does
// not pass through grey.
@Composable
private fun WordsVeil(veil: SceneVeil, barLift: Dp, foot: Dp?) {
    Canvas(Modifier.fillMaxSize()) {
        val clear = veil.color.copy(alpha = 0f)
        // A very tall date can cross the sun, and a wrapped prayer line can rise over the reflection.
        // Both are brighter than the sky and land sampled for the usual single lines.
        val atTop = veil.color.copy(alpha = if (veil.reach > .42f) maxOf(.65f, veil.top) else veil.top)
        val topEnd = size.height * (veil.reach + TOP_VEIL_FADE)
        drawRect(Brush.verticalGradient(0f to atTop, veil.reach / (veil.reach + TOP_VEIL_FADE) to atTop, 1f to clear, startY = 0f, endY = topEnd), size = Size(size.width, topEnd))
        val onWater = foot != null && (foot + barLift).toPx() > .245f * size.height
        val atBottom = veil.color.copy(alpha = if (onWater) maxOf(.62f, veil.bottom) else veil.bottom)
        // The foot stands [barLift] higher while the player bar floats under it, and its veil stands higher with it. The home's own foot is measured in dp, as it is placed and as tall as its text
        // is; a preview has no foot (and may be shorter than one), so its veil is a share of its height.
        val bottomStart: Float
        val riseShare: Float
        if (foot == null) {
            bottomStart = size.height * PREVIEW_VEIL_START - barLift.toPx()
            riseShare = PREVIEW_VEIL_RISE
        } else {
            val rise = FOOT_VEIL_RISE.toPx()
            bottomStart = size.height - (foot + barLift).toPx() - rise
            riseShare = rise / (size.height - bottomStart)
        }
        drawRect(
            Brush.verticalGradient(0f to clear, riseShare to atBottom, 1f to atBottom, startY = bottomStart, endY = size.height),
            topLeft = Offset(0f, bottomStart),
            size = Size(size.width, size.height - bottomStart),
        )
    }
}

// The share of the height the veil under the date takes to fade out once the date is behind it.
private const val TOP_VEIL_FADE = .072f

// The veil under the foot of a preview: from 80 % of the height, and its whole strength from 88 % (the share of the gradient that rises is 0.4).
private const val PREVIEW_VEIL_START = 0.80f
private const val PREVIEW_VEIL_RISE = 0.4f

// Over the top of the foot of the home the veil fades out over this stretch, so the first tier of the pill about the next prayer lies on a whole veil, as the contrast of the ink was worked out for.
private val FOOT_VEIL_RISE = 80.dp
