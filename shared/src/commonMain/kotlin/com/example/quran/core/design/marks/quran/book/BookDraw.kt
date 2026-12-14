package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

/** One drawing pass for startup, reading preferences and the wait for Arabic (Quran). */
internal fun DrawScope.drawBook(pose: BookPose, dark: Boolean, leaf: LeafGeometry) {
    val t = pose.time
    val progress = pose.cover
    val a = pose.firstLeaf
    val b = pose.secondLeaf
    val s = minOf(size.width / BOOK_VIEW_WIDTH, size.height / BOOK_VIEW_HEIGHT)
    scale(s, s, Offset.Zero) {
        translate(-BOOK_VIEW_X, 1f - BOOK_VIEW_Y) {
            drawGlow(Offset(75f, 60f), 73f, 61f, gold.copy(if (dark) .15f else .09f))
            drawStand(dark)
            translate(pose.shift, pose.settle) {
                drawPageBlock(t, false)
                drawPage(t, false)
                val cast = 54f * (1 - smooth(.82f, 1.66f, t))
                if (cast > 1) drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            black(.3f)
                        ), 75 - cast, 75f
                    ), Offset(75 - cast, 16.5f), Size(cast, 75f)
                )
                if (progress > .5f) {
                    val width = -cos(progress * PI).toFloat()
                    scale(width, 1f, Offset(75f, 54f)) { drawPageBlock(t, true) }
                }
                // At half-turn a surface moves from in front of the stack to behind it.
                if (progress >= .5f) turnCover(t, dark, progress)
                if (b < .5f) turnLeaf(leaf, b, true)
                if (b < 1f) turnLeaf(leaf, a, false)
                if (b >= 1f) drawPage(t, true) else if (b >= .5f) turnLeaf(leaf, b, true)
                if (progress < .5f) turnCover(t, dark, progress)
                drawLine(bronze, Offset(75f, 15f), Offset(75f, 95f), 1.0f)
                drawLine(pale, Offset(74.6f, 16f), Offset(74.6f, 94f), .4f)
                bookmark(pose, leaf.ribbon)
                // The gold catches the light as the book comes to rest.
                val glint = smooth(2.36f, 3.8f, t)
                if (glint > 0 && glint < 1) {
                    val x = 26 + 98 * glint
                    val at = Offset(x, 94f)
                    drawGlow(at, 10f, 2.1f, pale.copy(.8f * sin(glint * PI.toFloat())))
                }
            }
        }
    }
}
