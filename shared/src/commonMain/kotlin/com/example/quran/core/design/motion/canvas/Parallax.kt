package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** A bounded camera shared by both axes. Faster layers travel further under the same finger. */
class Parallax(val position: Float, private val unit: Float) {
    init {
        require(position in -1f..1f && unit.isFinite() && unit > 0) {
            "Expected camera position in [-1,1] and positive scale, got $position and $unit"
        }
    }

    fun shift(travel: Float): Float = position * travel * unit

    companion object {
        /** A vertical swipe can also move the view when there is no scrolling parent. */
        fun drag(position: Float, delta: Offset, viewport: Size, verticalWeight: Float = 0f): Float {
            require(viewport.width > 0 && viewport.height > 0) { "Empty parallax viewport $viewport" }
            val change = delta.x / viewport.width - delta.y / viewport.height * verticalWeight
            return (position + 2.4f * change).coerceIn(-1f, 1f)
        }
    }
}
