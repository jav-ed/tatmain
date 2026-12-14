package com.example.quran.core.design.scene.pictures

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.scene.light.BodyPath
import com.example.quran.core.design.scene.light.BodyStyle
import com.example.quran.core.design.scene.pictures.sky.DUNES_SCENE
import com.example.quran.core.design.scene.pictures.sky.OASIS_SCENE
import com.example.quran.core.design.scene.pictures.sky.OLIVE_SCENE
import com.example.quran.core.design.scene.pictures.sky.PLANT_SCENE
import com.example.quran.core.design.scene.pictures.sky.POSTER_SCENE
import com.example.quran.core.design.scene.pictures.sky.TREE_SCENE
import com.example.quran.core.design.scene.pictures.sky.STILLWATER_SCENE
import com.example.quran.core.design.scene.pictures.drawn.drawnScene
import com.example.quran.core.design.scene.time.Body
import com.example.quran.core.design.scene.time.SkyTone

/**
 * What a picture with a sky is made of, so one stack of layers draws them all: where its sky ends ([horizon], a share of the height), the [path] of the sun and the moon over it, what the ink
 * needs to know of it ([ground]), its [land] (drawn in the light of the moment, and lit by the sun when it is a body that lights the land) and how its sky ([banded]) and its bodies
 * ([bodyStyle]) are drawn. The land gets the time while the picture moves and whether a breeze is in it (`swaying`): a still picture gets second 0 and no breeze. [cutShare] is where on its path
 * (0 at the rise, 1 at the set) the land of the picture hides a good part of the sun (between a third and three fifths), for the windows of the settings that show what standing behind the land means. It is a number
 * found by looking at the window of each picture, as the land of a picture has no height to ask for, and each picture states its own.
 */
internal class SkyScene(
    val horizon: Float,
    val path: BodyPath,
    val ground: PictureGround,
    val land: @Composable (tone: SkyTone, body: Body?, time: FloatState, swaying: Boolean) -> Unit,
    val cutShare: Float,
    val banded: Boolean = false,
    val bodyStyle: BodyStyle = BodyStyle.Glow,
)

/** The scene of a picture that has a sky; the moon of the month is the dunes under the night. */
internal fun ScenePicture.skyScene(): SkyScene = when (this) {
    ScenePicture.Dunes, ScenePicture.Moon -> DUNES_SCENE
    ScenePicture.Stillwater -> STILLWATER_SCENE
    ScenePicture.Oasis -> OASIS_SCENE
    ScenePicture.Tree -> TREE_SCENE
    ScenePicture.OliveTree -> OLIVE_SCENE
    ScenePicture.Plant -> PLANT_SCENE
    ScenePicture.Poster -> POSTER_SCENE
    ScenePicture.Town, ScenePicture.Valley, ScenePicture.Coast, ScenePicture.Courtyard -> drawnScene(checkNotNull(drawing))
    ScenePicture.Sundial, ScenePicture.Lattice, ScenePicture.Grove, ScenePicture.Pattern, ScenePicture.Quiet -> error("$this has no sky to build a scene from")
}
