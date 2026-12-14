package com.example.quran.core.design.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.quran.core.design.scene.pictures.skyScene
import com.example.quran.core.design.scene.stillwater.bankHeightAt
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.drawing.Drawing

/** Returns a position relative to the visible water, or null for a tap on land or sky. */
internal class WaterSurface private constructor(
    private val picture: ScenePicture,
    private val coast: Drawing? = null,
) {
    private val horizon = picture.skyScene().horizon

    fun point(tap: Offset, viewport: Size, pan: Float): Offset? {
        if (viewport.isEmpty()) return null
        val x = tap.x / viewport.width
        val y = tap.y / viewport.height
        if (x !in 0f..1f || y !in horizon..1f) return null
        val shore = pan * viewport.minDimension / viewport.width
        val top = when {
            coast != null -> {
                val unit = viewport.width / coast.width
                val water = checkNotNull(coast.water) { "By the sea needs a water layer for touch ripples" }
                val sheetY = (tap.y - horizon * viewport.height) / unit
                // The quay covers the bottom of the sea. Use its actual profile from the downloaded drawing.
                val sheetX = tap.x / unit - pan * COAST_TRAVEL
                for (i in water[1].toInt() + 1..coast.layers.lastIndex) {
                    if (sheetY >= shoreAt(coast.layers[i].ground, sheetX)) return null
                }
                horizon + water[0] * unit / viewport.height
            }
            picture == ScenePicture.Stillwater -> {
                if (y >= bankHeightAt(x - shore * BANK_TRAVEL)) return null
                horizon
            }
            else -> horizon
        }
        if (top >= 1f || y < top) return null
        return Offset(x, ((y - top) / (1f - top)).coerceIn(0f, 1f))
    }

    private fun shoreAt(points: List<List<Float>>, x: Float): Float {
        if (x <= points.first()[0]) return points.first()[1]
        for (index in 1..points.lastIndex) {
            val (right, high) = points[index]
            if (right < x) continue
            val (left, low) = points[index - 1]
            return low + (high - low) * (x - left) / (right - left)
        }
        return points.last()[1]
    }

    companion object {
        const val COAST_TRAVEL = 9f
        const val BANK_TRAVEL = .125f

        fun of(picture: ScenePicture, drawing: Drawing?): WaterSurface? = when (picture) {
            ScenePicture.Stillwater, ScenePicture.Oasis -> WaterSurface(picture)
            ScenePicture.Coast -> WaterSurface(picture,
                checkNotNull(drawing) { "Cannot preview the coast without its downloaded drawing" })
            else -> null
        }
    }
}
