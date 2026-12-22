package com.example.quran.core.design.marks.drawings

import androidx.compose.ui.geometry.Offset
import com.example.quran.core.design.marks.MARK_FRAME
import com.example.quran.core.design.marks.Mark
import com.example.quran.core.design.marks.MarkPart
import com.example.quran.core.design.marks.MarkTone
import com.example.quran.core.design.marks.Wake

// The four marks that came with the emblems of the duas. Parts come in the order they are drawn on, and a later part lies over an earlier one.

// Two open hands side by side in wide sleeves: the gesture of a dua. Made for the left hand and mirrored for the right; the light still falls from the left, so the lit half of the right palm is the
// inner one. The hands rise a little when the emblem wakes, as hands do when a dua begins. No light and no dot above them: a dot in a ring once read as an eye.
internal fun openHands(): Mark = Mark(hand(mirrored = false) + hand(mirrored = true))

private fun hand(mirrored: Boolean): List<MarkPart> {
    fun p(x: Float, y: Float) = at(if (mirrored) MARK_FRAME - x else x, y)
    // The half on the side of the thumb and the half on the side of the other hand.
    fun halves(outer: String, inner: String) = if (mirrored) cut(drawn(inner).mirrored(), drawn(outer).mirrored()) else cut(drawn(outer), drawn(inner))
    val parts = finger(p(30f, 70f), p(14.6f, 51.6f), 9.4f, 6.6f) +
        finger(p(26.6f, 60f), p(22.2f, 33.2f), 7.4f, 6.4f) + finger(p(33.2f, 59f), p(29.6f, 24.6f), 7.4f, 6.5f) +
        finger(p(39.8f, 59.5f), p(37.2f, 25.6f), 7.2f, 6.3f) + finger(p(45.4f, 62f), p(44.2f, 35.2f), 6.4f, 5.6f) +
        halves("M22.8 56C27 54.6 32 54.2 36.6 54.8C34.2 63 34.8 72 37.4 80.5L29.8 80.5C29.6 76.5 27.4 74 25.2 70C23.4 66.4 22.8 61 22.8 56Z", "M36.6 54.8C41 55 45.4 56.2 48.6 58.4C49 67 47.8 74 46.4 80.5L37.4 80.5C34.8 72 34.2 63 36.6 54.8Z") +
        halves("M26.4 82.8Q32 81.6 37.6 82.8L37.6 95Q29 95.6 21 93Q24.6 88.6 26.4 82.8Z", "M37.6 82.8Q43 81.6 48.2 82.8L48.6 94Q43 95.4 37.6 95Z")
    // A hand moves as one piece, about its wrist.
    val wrist = p(37f, 82f)
    return parts.map { MarkPart(it.path, it.tone, it.stroke, Wake.Fall, it.pivot ?: wrist, it.joined) }
}

// Rain on water: a drop and the waves it makes where it lands, each wider and quieter than the one before. The waves are open: closed rings under a drop looked like an eye.
internal fun rain(): Mark {
    val landing = at(50f, 80f)
    fun wave(data: String, tone: MarkTone) = MarkPart(drawn(data), tone, wake = Wake.Spread, pivot = landing)
    return Mark(
        cut(
            drawn("M50 6C46 19 30 34 30 50A20 20 0 0 0 50 70C43 56 57 34 50 6Z"),
            drawn("M50 6C54 19 70 34 70 50A20 20 0 0 1 50 70C43 56 57 34 50 6Z"),
            Wake.Fall, at(50f, 70f),
        ) + wave("M39 80.5Q50 88 61 80.5Q50 84.4 39 80.5Z", LIT) + wave("M26 81Q50 97.5 74 81Q50 92.8 26 81Z", HALF_LIT) + wave("M13 82C37.7 98.7 62.3 98.7 87 82C62.3 95.1 37.7 95.1 13 82Z", SHADED),
    )
}

// A lantern: a ring and a dome, two side panes, a window with a pointed arch where the flame burns, and a foot. A light that shows the way.
internal fun lantern(): Mark {
    val flame = at(50f, 71f)
    return Mark(
        listOf(MarkPart(circle(at(50f, 8.5f), 4f), LIT, stroke = 1.8f)) +
            cut(drawn("M50 13L50 33L31 33C33 25 44 23 50 13Z"), drawn("M50 13C56 23 67 25 69 33L50 33Z")) +
            cut(drawn("M28 35L50 35L50 39L28 39Z"), drawn("M50 35L72 35L72 39L50 39Z")) +
            cut(drawn("M31 41L40 41L40 77L33 77L25.5 55Z"), drawn("M60 41L69 41L74.5 55L67 77L60 77Z")) +
            MarkPart(drawn("M42 77L42 54C42 47.5 47 45 50 41.5C53 45 58 47.5 58 54L58 77Z"), HALF_LIT, stroke = 1.7f) +
            MarkPart(drawn("M50 50C46.5 57 45 60.5 45.6 64.5C46.2 68.8 48 70.5 50 71Z"), LIT, wake = Wake.Flicker, pivot = flame) +
            MarkPart(drawn("M50 50C53.5 57 55 60.5 54.4 64.5C53.8 68.8 52 70.5 50 71Z"), HALF_LIT, wake = Wake.Flicker, pivot = flame, joined = true) +
            cut(drawn("M31 79L50 79L50 83L33 83Z"), drawn("M50 79L69 79L67 83L50 83Z")) +
            cut(drawn("M39 85L50 85L50 92.5Q42 91 39 85Z"), drawn("M61 85L50 85L50 92.5Q58 91 61 85Z")),
    )
}

// The sun at the edge of the day: a half sun with its rays over the horizon, and its light on the water below, shorter line by line.
internal fun horizon(): Mark {
    val sun: Offset = at(50f, 60f)
    val rays = (1..7).flatMap { step ->
        val outward = toward(180f + step * 22.5f)
        val length = if (step % 2 == 0) 21f else 13f
        // The rays swell one after another round the sun when the emblem wakes.
        cutLeaf(sun + outward * 23f, sun + outward * (23f + length / 2), sun + outward * (23f + length), 5.4f, 0.3f, Wake.Shine)
    }
    fun water(half: Float, y: Float, width: Float, tone: MarkTone) = MarkPart(line(at(50f - half, y), at(50f + half, y)), tone, stroke = width)
    return Mark(
        listOf(water(42f, 65f, 2.2f, LIT)) + cut(drawn("M50 41A19 19 0 0 0 31 60L50 60Z"), drawn("M50 41A19 19 0 0 1 69 60L50 60Z"), pivot = sun) + rays +
            listOf(water(30f, 73f, 2f, HALF_LIT), water(19f, 80.5f, 1.8f, HALF_LIT), water(9f, 87.5f, 1.6f, SHADED)),
    )
}
