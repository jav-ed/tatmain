package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*

// The illustrated materials keep the same jade cloth and ivory paper across themes.
internal val cedar = Color(0xff492920)
internal val deep = Color(0xff062927)
internal val jade = Color(0xff14534d)
internal val gold = Color(0xffdca451)
internal val pale = Color(0xffffebaa)
internal val bronze = Color(0xff97632d)
internal val paper = Color(0xfffff5db)
internal val shadow = Color(0xff281a15)
internal val brass = Brush.linearGradient(
    listOf(bronze, pale, gold, pale, bronze, gold),
    Offset(23f, 19f),
    Offset(72f, 94f)
)
internal val silk = Brush.linearGradient(
    listOf(Color(0xff102f32), jade, Color(0xff0a3f40), deep),
    Offset(23f, 19f),
    Offset(73f, 94f)
)

internal fun black(opacity: Float) = Color.Black.copy(alpha = opacity)
