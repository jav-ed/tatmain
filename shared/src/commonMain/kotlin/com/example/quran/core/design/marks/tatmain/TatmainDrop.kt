package com.example.quran.core.design.marks.tatmain

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

// Morning Dew (Cb). make_icons.py reads this exact path for every platform. The reflection is a hole.
internal const val MORNING_DEW = "M32 1C30 15 17 32 17 46A15 15 0 0 0 47 46C47 32 34 15 32 1ZM28 32C22 38 20 49 26 51C30 52 25 44 28 32Z"

// Anchor the menu reveal and welcome motion at the heart of the bowl in the 64-unit view.
internal const val DROP_ANCHOR_FRACTION = 42f / 64f

@Composable
internal fun TatmainDrop(ink: Color, modifier: Modifier) {
    val drop = remember {
        PathParser().parsePathString(MORNING_DEW).toPath().apply { fillType = PathFillType.EvenOdd }
    }
    Canvas(modifier) {
        val k = minOf(size.width / 32f, size.height / 64f)
        translate(center.x, center.y) {
            scale(k, k, pivot = Offset.Zero) {
                translate(-32f, -32f) { drawPath(drop, ink) }
            }
        }
    }
}
