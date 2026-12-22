package com.example.quran.core.design.marks.drawings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.marks.Mark
import com.example.quran.core.design.marks.MarkPart
import com.example.quran.core.design.marks.Wake

// An olive branch: a curved stem with leaves to both sides and one at its end, and two olives that hang free under it.
internal fun oliveBranch(): Mark {
    val from = at(23f, 92f)
    val bend = at(36f, 46f)
    val to = at(74f, 17f)
    val parts = mutableListOf(MarkPart(curve(from, bend, to), HALF_LIT, stroke = 2.2f))
    // Where a leaf leaves the stem and to which side.
    listOf(0.24f to -1f, 0.4f to 1f, 0.46f to -1f, 0.63f to 1f, 0.68f to -1f, 0.82f to 1f).forEachIndexed { index, (t, side) ->
        val base = onCurve(from, bend, to, t)
        val forward = alongCurve(from, bend, to, t)
        val outward = forward.turned(side * (52f - index * 3f))
        val length = 29f - index * 1.6f
        parts += cutLeaf(base, base + outward * (length / 2) + forward * 3.5f, base + outward * length, 8.6f, 0.46f, Wake.Sway)
    }
    parts += cutLeaf(to, at(80f, 13f), at(88f, 5f), 7.4f, 0.45f, Wake.Sway)
    for ((olive, stem) in listOf(at(60f, 55f) to at(53f, 44f), at(45f, 77f) to at(34.5f, 66f))) {
        val (x, y) = olive
        parts += MarkPart(curve(stem, at(x - 1f, stem.y + 2f), at(x, y + 1f)), HALF_LIT, stroke = 1.4f)
        parts += cut(
            drawn("M$x ${y}C${x - 7f} ${y + 1f} ${x - 6.6f} ${y + 12f} $x ${y + 13f}Z"),
            drawn("M$x ${y}C${x + 7f} ${y + 1f} ${x + 6.6f} ${y + 12f} $x ${y + 13f}Z"),
        )
    }
    return Mark(parts)
}

// A date palm: a trunk of rings that widens to its foot, and a crown of fronds that rise and hang.
internal fun datePalm(): Mark {
    val crown = at(50f, 39f)
    fun rings(side: Float) = Path().apply {
        for (ring in 0 until 6) {
            val top = 45f + ring * 8f
            val foot = top + 6.6f
            fun half(y: Float) = 3.1f + (y - 45f) * 0.055f + (y - 84f).coerceAtLeast(0f) * 0.35f
            addPath(polygon(50f to top, 50f + side * (half(top) + 0.9f) to top, 50f + side * (half(foot) - 0.3f) to foot, 50f to foot))
        }
    }
    // How each frond bends, where it ends and how wide it is, from the one that stands to the ones that hang.
    val fronds = listOf(
        Triple(at(50f, 16f), at(50f, 4f), 8f),
        Triple(at(33f, 17f), at(25f, 10f), 8f), Triple(at(67f, 17f), at(75f, 10f), 8f),
        Triple(at(26f, 24f), at(8f, 27f), 8.4f), Triple(at(74f, 24f), at(92f, 27f), 8.4f),
        Triple(at(30f, 32f), at(11f, 50f), 8.6f), Triple(at(70f, 32f), at(89f, 50f), 8.6f),
        Triple(at(37f, 40f), at(26f, 63f), 7.6f), Triple(at(63f, 40f), at(74f, 63f), 7.6f),
    ).flatMap { (bend, tip, width) -> cutLeaf(crown, bend, tip, width, 0.45f, Wake.Sway) }
    return Mark(cut(rings(-1f), rings(1f), pivot = at(50f, 92f)) + fronds)
}

// An ear of grain on its stalk: kernels in pairs with their fine awns, and two long leaves. What is given grows many times over.
internal fun earOfGrain(): Mark {
    val from = at(46f, 95f)
    val bend = at(46f, 58f)
    val to = at(56f, 18f)
    val awns = Path()
    val kernels = (0 until 5).flatMap { pair ->
        val t = 0.44f + pair * 0.125f
        val base = onCurve(from, bend, to, t)
        val forward = alongCurve(from, bend, to, t)
        val length = 16.5f - pair * 0.7f
        listOf(-1f, 1f).flatMap { side ->
            val outward = Offset(-forward.y, forward.x) * side
            val leaving = forward * 0.8f + outward * 0.62f
            val tip = base + forward * (length * 0.98f) + outward * (length * 0.46f)
            // The awns get shorter toward the tip of the ear, so the ear ends in its last kernel and not in lines.
            awns.addPath(bar(tip, tip + forward * (10.5f - pair * 1.1f) + outward * 3.4f, 0.9f))
            cutLeaf(base, base + leaving * (length * 0.45f) + outward * 2.6f, tip, 8.4f, 0.5f, Wake.Sway)
        }
    }
    return Mark(
        listOf(MarkPart(curve(from, bend, to), HALF_LIT, stroke = 2f)) +
            cutLeaf(at(46f, 84f), at(26f, 74f), at(17f, 50f), 9f, 0.4f, Wake.Sway) + cutLeaf(at(46f, 78f), at(66f, 74f), at(79f, 58f), 8.4f, 0.4f, Wake.Sway) +
            MarkPart(awns, HALF_LIT) + kernels + cutLeaf(onCurve(from, bend, to, 0.98f), at(58f, 11f), at(60f, 4f), 7.6f, 0.45f, Wake.Sway),
    )
}

private fun Offset.turned(degrees: Float): Offset = toward(degrees).let { Offset(x * it.x - y * it.y, x * it.y + y * it.x) }
