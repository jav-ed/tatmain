package com.example.quran.core.design.scene.window

import androidx.compose.runtime.Immutable
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.scene.Scene

/**
 * A view onto a scene at one moment, for a screen that shows a part of it beside its own content (the head of the player, its window for a recording played whole). Only a picture with a sky
 * has a land to stand on and an hour to show; a picture of the theme's paper ([com.example.quran.core.scene.ScenePicture.usesTheme]) or the patterns would be paper behind paper, so they give
 * no view. The scene stands still in a view: a moving part beside words that are read draws the eye from them.
 */
@Immutable
class SceneView private constructor(val scene: Scene, val sky: SkyNow) {
    companion object {
        /** The view onto [scene] under [sky], or null when its picture has no sky. */
        fun of(scene: Scene, sky: SkyNow): SceneView? = if (scene.picture.hasSky) SceneView(scene.still(), sky) else null
    }
}
