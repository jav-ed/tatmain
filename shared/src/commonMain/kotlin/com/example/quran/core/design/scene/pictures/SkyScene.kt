package com.example.quran.core.design.scene.pictures

import com.example.quran.core.design.scene.SceneCamera
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.pictures.sky.STILLWATER_SCENE
import com.example.quran.core.design.scene.pictures.drawn.drawnScene
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone

/**
 * What a picture with a sky is made of, so one stack of layers draws them all: where its sky ends ([horizon], a share of the height), the [path] of the sun and the moon over it, what the ink
 * needs to know of it ([ground]), its [land] (drawn in the light of the moment, and lit by the sun when it is a body that lights the land).
 * The land gets the time while the picture moves and whether a breeze is in it (`swaying`): a still picture gets second 0 and no breeze. [cutShare] is where on its path
 * (0 at the rise, 1 at the set) the land of the picture hides a good part of the sun (between a third and three fifths), for the windows of the settings that show what standing behind the land means. It is a number
 * found by looking at the window of each picture, as the land of a picture has no height to ask for, and each picture states its own.
 */
internal class SkyScene(
    val horizon: Float,
    val path: BodyPath,
    val ground: PictureGround,
    val land: @Composable (tone: SkyTone, body: Body?, time: FloatState, swaying: Boolean, camera: SceneCamera) -> Unit,
    val cutShare: Float,
)

/** The scene of a drawn picture that has a sky. The painted pictures draw their own sky in their shader and have none here. */
internal fun ScenePicture.skyScene(): SkyScene = when (this) {
    ScenePicture.Stillwater -> STILLWATER_SCENE
    ScenePicture.Courtyard -> drawnScene(checkNotNull(drawing))
    ScenePicture.Dunes, ScenePicture.Oasis, ScenePicture.OliveTree, ScenePicture.Coast, ScenePicture.MountainLake, ScenePicture.SunlitCourtyard,
    ScenePicture.DistantStorm, ScenePicture.Grotto, ScenePicture.RainOnGlass, ScenePicture.Lattice, ScenePicture.Moon, ScenePicture.Ebru,
    ScenePicture.Grove, ScenePicture.Pattern, ScenePicture.Quiet -> error("$this has no sky to build a scene from")
}
