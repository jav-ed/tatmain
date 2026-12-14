package com.example.quran.core.design.scene

import com.example.quran.core.design.motion.canvas.RipplePlayback

/** Only drawing reads the position. Home follows a slide, the full-screen preview follows a drag. */
internal class SceneCamera(
    val water: RipplePlayback? = null,
    val vertical: () -> Float = { 0f },
    val position: () -> Float,
) {
    companion object {
        val Fixed = SceneCamera { 0f }
    }
}
