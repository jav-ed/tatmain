package com.example.quran.core.design.scene.window

import androidx.compose.runtime.Immutable
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.scene.Scene

/**
 * A view onto a scene at one moment, for a screen that shows a part of it beside its own content (the head of the player, its window for a recording played whole, the prayer times).
 * Only a painting or a website background has a sky to show; the quiet page of the theme would be paper behind paper and the plain sky an empty band, so they have no view. The scene stands still in a view: a moving part beside words
 * that are read draws the eye from them, so a painting shows one still frame of its shader there.
 */
@Immutable
class SceneView private constructor(val scene: Scene, val sky: SkyNow) {
    companion object {
        /** The view onto [scene] under [sky], or null when its picture is the quiet page or the plain sky. */
        fun of(scene: Scene, sky: SkyNow): SceneView? = if (scene.picture.painted != null || scene.picture.place != null) SceneView(scene.still(), sky) else null
    }
}
