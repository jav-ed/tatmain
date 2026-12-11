package com.example.quran.feature.home.slides

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.icons.LucideIcons

/** How the home draws the ways of a finger. What a way does is the geometry of [FingerDirection]; what each one brings is the reader's choice ([com.example.quran.core.home.HomeSettings]), not a table here. */
object HomeDirections {
    /** The chevron that points the way the finger goes: on the line at the bottom and in the arrows at the edges. Draw it with mirrors = false, the way of a finger is a place on the glass. */
    fun chevronOf(direction: FingerDirection): ImageVector = when (direction) {
        FingerDirection.Up -> LucideIcons.ChevronUp
        FingerDirection.Down -> LucideIcons.ChevronDown
        FingerDirection.Right -> LucideIcons.ChevronRight
        FingerDirection.Left -> LucideIcons.ChevronLeft
    }
}
