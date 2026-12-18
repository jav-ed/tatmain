package com.example.quran.core.design.scene

import com.example.quran.core.design.motion.canvas.RipplePlayback
import com.example.quran.core.design.gestures.FingerDirection

/** Only drawing reads the position. Home follows a slide, the full-screen preview follows a drag. */
internal class SceneCamera(
    val water: RipplePlayback? = null,
    // Navigation moves the existing graphics layer. Only the interactive viewer needs new scene geometry.
    val horizontal: () -> Float = { 0f },
    val vertical: () -> Float = { 0f },
    // The picture is enlarged by this share on each side for as long as it is shown, not by the share it has travelled: an enlargement that followed the finger read as a stretch from one
    // pinned edge (owner, 2026-12-18), a fixed one leaves a pure slide. It must cover the largest share [horizontal] and [vertical] can reach, or panWithinFrame fails.
    val margin: Float = 0f,
    val position: () -> Float = { 0f },
) {
    companion object {
        val Fixed = SceneCamera()

        /** Read only in graphicsLayer. In particular, keep the lake's shoreline and trees cached throughout the drag. */
        fun following(direction: () -> FingerDirection?, progress: () -> Float): SceneCamera {
            val travel = .018f
            fun shift(x: Float, y: Float) = (direction()?.along(x, y) ?: 0f) * progress()
            return SceneCamera(horizontal = { shift(travel, 0f) }, vertical = { shift(0f, travel) }, margin = travel)
        }
    }
}
