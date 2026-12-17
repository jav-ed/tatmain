package com.example.quran.core.design.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.quran.core.design.scene.pictures.skyScene
import com.example.quran.core.design.scene.stillwater.bankHeightAt
import com.example.quran.core.scene.ScenePicture

/** Returns a position relative to the visible water, or null for a tap on land or sky. */
internal class WaterSurface private constructor(private val picture: ScenePicture) {
    private val horizon = picture.skyScene().horizon

    fun point(tap: Offset, viewport: Size, pan: Float): Offset? {
        if (viewport.isEmpty()) return null
        val x = tap.x / viewport.width
        val y = tap.y / viewport.height
        if (x !in 0f..1f || y !in horizon..1f) return null
        val shore = pan * viewport.minDimension / viewport.width
        val top = when {
            picture == ScenePicture.Stillwater -> {
                if (y >= bankHeightAt(x - shore * BANK_TRAVEL)) return null
                horizon
            }
            else -> horizon
        }
        if (top >= 1f || y < top) return null
        return Offset(x, ((y - top) / (1f - top)).coerceIn(0f, 1f))
    }

    companion object {
        const val BANK_TRAVEL = .125f

        fun of(picture: ScenePicture): WaterSurface? = when (picture) {
            ScenePicture.Stillwater -> WaterSurface(picture)
            else -> null
        }
    }
}
