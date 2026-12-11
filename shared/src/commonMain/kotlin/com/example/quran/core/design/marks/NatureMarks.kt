package com.example.quran.core.design.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

// An olive branch: a curved stem with leaves in pairs along it, getting smaller toward the tip, a leaf at the end and two olives.
internal fun oliveBranch(): Mark {
    val from = at(22f, 92f)
    val control = at(38f, 40f)
    val to = at(78f, 14f)
    fun onStem(t: Float) = from * ((1 - t) * (1 - t)) + control * (2 * (1 - t) * t) + to * (t * t)
    fun alongStem(t: Float): Offset {
        val direction = (control - from) * (2 * (1 - t)) + (to - control) * (2 * t)
        return direction / direction.getDistance()
    }
    val parts = mutableListOf(MarkPart(curve(from, control, to), MarkTone.Strong, stroke = 2.4f))
    val steps = listOf(0.2f, 0.34f, 0.48f, 0.62f, 0.76f)
    steps.forEachIndexed { index, t ->
        val base = onStem(t)
        val forward = alongStem(t)
        val length = 20f - 2.2f * index
        // The leaves of a pair leave the stem to both sides and lean forward, along it.
        for (side in listOf(-1f, 1f)) {
            val outward = Offset(-forward.y, forward.x) * side
            val tip = base + (forward * 0.55f + outward * 0.85f) * length
            // The leaves sway about the point where they leave the stem when the emblem wakes.
            parts += MarkPart(leaf(base, tip, 4.6f), MarkTone.Body, wake = Wake.Sway, pivot = base)
        }
    }
    parts += MarkPart(leaf(onStem(0.95f), onStem(0.95f) + alongStem(0.95f) * 14f, 4f), MarkTone.Body, wake = Wake.Sway, pivot = onStem(0.95f))
    for (spot in listOf(0.41f to 1f, 0.69f to -1f)) {
        val base = onStem(spot.first)
        val outward = Offset(-alongStem(spot.first).y, alongStem(spot.first).x) * spot.second
        parts += MarkPart(circle(base + outward * 7f, 3.1f), MarkTone.Strong)
    }
    return Mark(parts)
}

// A date palm: the trunk narrowing upward, a crown of fronds that arch and hang, and a bunch of dates under the crown.
internal fun datePalm(): Mark {
    val crown = at(50f, 46f)
    val trunk = Path().apply {
        moveTo(43f, 94f)
        quadraticTo(47f, 70f, 48f, 46f)
        lineTo(52f, 46f)
        quadraticTo(53f, 70f, 57f, 94f)
        close()
    }
    // The tip of each frond and how far its middle hangs: the outer ones hang, the upper ones stand.
    val fronds = listOf(at(12f, 52f) to 8f, at(18f, 28f) to 4f, at(36f, 12f) to 0f, at(64f, 12f) to 0f, at(82f, 28f) to 4f, at(88f, 52f) to 8f)
        .map { (tip, droop) -> MarkPart(leaf(crown, tip, 6f, droop), MarkTone.Body, wake = Wake.Sway, pivot = crown) }
    return Mark(
        listOf(MarkPart(trunk, MarkTone.Shade)) + fronds + listOf(
            MarkPart(circle(at(45.5f, 52f), 2.8f), MarkTone.Strong),
            MarkPart(circle(at(54.5f, 52f), 2.8f), MarkTone.Strong),
            MarkPart(circle(at(50f, 57f), 2.8f), MarkTone.Strong),
        ),
    )
}

// A young plant: a little ground, a stem and three leaves, the way a Quran-and-nature page shows growth.
internal fun sprout(): Mark {
    val ground = Path().apply {
        moveTo(24f, 90f)
        quadraticTo(50f, 76f, 76f, 90f)
        close()
    }
    return Mark(
        listOf(
            MarkPart(ground, MarkTone.Faint),
            MarkPart(curve(at(50f, 86f), at(48f, 62f), at(52f, 40f)), MarkTone.Strong, stroke = 2.6f),
            MarkPart(leaf(at(50f, 66f), at(20f, 44f), 5.5f), MarkTone.Body, wake = Wake.Sway, pivot = at(50f, 66f)),
            MarkPart(leaf(at(51f, 54f), at(82f, 28f), 6f), MarkTone.Body, wake = Wake.Sway, pivot = at(51f, 54f)),
            MarkPart(leaf(at(52f, 40f), at(55f, 14f), 4.2f), MarkTone.Body, wake = Wake.Sway, pivot = at(52f, 40f)),
        ),
    )
}
