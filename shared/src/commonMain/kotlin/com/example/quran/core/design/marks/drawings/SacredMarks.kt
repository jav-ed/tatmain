package com.example.quran.core.design.marks.drawings

import com.example.quran.core.design.marks.Mark
import com.example.quran.core.design.marks.MarkPart
import com.example.quran.core.design.marks.MarkTone
import com.example.quran.core.design.marks.Wake

// The Quran open on its stand: two pages that meet at the spine, lines on them and the crossed boards of a rehal under the book.
internal fun quranOnItsStand(): Mark {
    // The lines are cut into the pages, darker than either of them.
    val lines = listOf(42.5f, 48.5f, 54.5f).flatMap { y ->
        listOf(
            MarkPart(curve(at(21f, y - 1f), at(33f, y - 2f), at(44f, y + 2f)), MarkTone.Faint, stroke = 1.7f),
            MarkPart(curve(at(56f, y + 2f), at(67f, y - 2f), at(79f, y - 1f)), MarkTone.Faint, stroke = 1.7f, joined = true),
        )
    }
    return Mark(
        listOf(MarkPart(bar(at(72f, 94f), at(30f, 62.5f), 5.4f), SHADED), MarkPart(bar(at(28f, 94f), at(70f, 62.5f), 5.4f), LIT)) +
            cut(drawn("M50 38Q34 30 12 34L12 65Q34 60 50 68Z"), drawn("M50 38Q66 30 88 34L88 65Q66 60 50 68Z"), pivot = at(50f, 68f)) + lines,
    )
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

// The crescent: a wide lit edge and a shaded one that meet in a ridge from horn to horn. It breathes once when the emblem wakes.
internal fun moon(): Mark = Mark(cut(drawn("M85.8 63.93A39 39 0 1 1 49.44 12A35.2 35.2 0 1 0 85.8 63.93Z"), drawn("M85.8 63.93A35.2 35.2 0 1 1 49.44 12A32.4 32.4 0 1 0 85.8 63.93Z"), Wake.Breathe, at(49f, 51f)))
