package com.example.quran.core.design.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

// The Quran open on its stand: two pages that meet at the spine, lines of text on them and the crossed boards of a rehal under the book.
internal fun quranOnItsStand(): Mark {
    val leftPage = Path().apply {
        moveTo(50f, 38f)
        quadraticTo(34f, 30f, 14f, 34f)
        lineTo(14f, 64f)
        quadraticTo(34f, 60f, 50f, 68f)
        close()
    }
    val rightPage = Path().apply {
        moveTo(50f, 38f)
        quadraticTo(66f, 30f, 86f, 34f)
        lineTo(86f, 64f)
        quadraticTo(66f, 60f, 50f, 68f)
        close()
    }
    val parts = mutableListOf(
        MarkPart(bar(at(28f, 94f), at(70f, 62.5f), 5f), MarkTone.Strong),
        MarkPart(bar(at(72f, 94f), at(30f, 62.5f), 5f), MarkTone.Strong),
        MarkPart(leftPage, MarkTone.Body),
        MarkPart(rightPage, MarkTone.Body),
        MarkPart(curve(at(50f, 38f), at(50f, 53f), at(50f, 68f)), MarkTone.Faint, stroke = 1.8f),
    )
    // Lines of text, three on each page.
    for (y in listOf(42f, 48f, 54f)) {
        parts += MarkPart(curve(at(21f, y), at(32f, y), at(44f, y)), MarkTone.Faint, stroke = 1.8f)
        parts += MarkPart(curve(at(56f, y), at(68f, y), at(79f, y)), MarkTone.Faint, stroke = 1.8f)
    }
    return Mark(parts)
}

// The Kaaba as a cube seen from a corner: front, side and top in three tones, the belt of the kiswa across the upper part of both walls, and the door.
internal fun kaaba(): Mark = Mark(
    listOf(
        MarkPart(polygon(14f to 42f, 58f to 42f, 58f to 90f, 14f to 90f), MarkTone.Body),
        MarkPart(polygon(58f to 42f, 86f to 34f, 86f to 82f, 58f to 90f), MarkTone.Shade),
        MarkPart(polygon(14f to 42f, 42f to 34f, 86f to 34f, 58f to 42f), MarkTone.Light),
        MarkPart(polygon(14f to 52f, 58f to 52f, 58f to 58f, 14f to 58f), MarkTone.Strong),
        MarkPart(polygon(58f to 52f, 86f to 44f, 86f to 50f, 58f to 58f), MarkTone.Strong),
        MarkPart(polygon(42f to 66f, 52f to 66f, 52f to 82f, 42f to 82f), MarkTone.Strong),
    ),
)

// The moon: a crescent in the full colour inside the faint circle of the whole moon.
internal fun moon(): Mark = Mark(
    listOf(
        // The thin ring round the moon breathes when the emblem wakes.
        MarkPart(circle(Offset(50f, 50f), 34f), MarkTone.Faint, stroke = 1.6f, wake = Wake.Breathe),
        MarkPart(crescent(Offset(50f, 50f), 34f, openingDegrees = -40f), MarkTone.Strong),
    ),
)
