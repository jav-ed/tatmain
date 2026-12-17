package com.example.quran.core.design.scene

import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.design.scene.pictures.skyScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * On the adhan screen the phrase stands in the middle, and every picture with a sky is lowered so its subject stands under it with room for the arch of the sun and the moon. A new picture with
 * a tall subject would otherwise put it behind the words, which a single picture of one hour can miss.
 */
class SceneDropTest {
    private val wordsBottom = 0.6f

    @Test
    fun everyPictureWithASkyIsLoweredUnderTheWords() {
        ScenePicture.entries.filter { it.hasSky }.forEach { picture ->
            val spec = picture.skyScene()
            val drop = picture.landDropUnder(wordsBottom)
            assertTrue(spec.ground.subjectTop + drop > wordsBottom, "the subject of $picture begins at ${spec.ground.subjectTop + drop}, the words end at $wordsBottom")
            assertTrue(spec.horizon + drop > wordsBottom + 0.1f, "the horizon of $picture lies at ${spec.horizon + drop}, too close under the words for the arch of the sun")
        }
    }

    @Test
    fun aPictureWithNoSkyIsNotLowered() {
        // The painted pictures draw their own sky in their shader and are never lowered either.
        (listOf(ScenePicture.Grove, ScenePicture.Pattern, ScenePicture.Quiet) + ScenePicture.entries.filter { it.painted != null }).forEach { picture ->
            assertEquals(0f, picture.landDropUnder(wordsBottom), "$picture has no sky to fill the room it would leave")
        }
    }
}
