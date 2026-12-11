package com.example.quran.core.design.marks.emblems

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import com.example.quran.core.design.marks.MARK_FRAME
import com.example.quran.core.design.marks.Mark
import com.example.quran.core.design.marks.MarkPart
import com.example.quran.core.design.marks.MarkTone
import com.example.quran.core.design.marks.Wake
import com.example.quran.core.design.marks.arc
import com.example.quran.core.design.marks.at
import com.example.quran.core.design.marks.circle
import com.example.quran.core.design.marks.curve
import com.example.quran.core.design.marks.ellipse
import com.example.quran.core.design.marks.leaf
import com.example.quran.core.design.marks.line
import com.example.quran.core.design.marks.polygon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// The four marks that are new with the emblems, made from the shapes of the marks. Parts come in the order they are drawn on, and a later part lies over an earlier one.

// Two open hands side by side with a small flame rising between them: the gesture of a dua, and a light. A hand is a thick round stroke for the palm and four thinner ones for the fingers, made for the left
// hand and mirrored across the middle for the right. There is no thumb on purpose: a thumb drawn as a stroke made a letter W in the middle with the palms, and one in the tone of the palm made a lump, while
// the hands read as hands without it. The light is a flame and never a ring with a dot: that one read as an eye above the hands (a bullseye, or the nazar bead against the evil eye), which has no place
// beside a dua. The two hands open at the same time when the mark draws on: every step is a part of the left hand and the same part of the right. The fingers come before the palms, because a palm
// that is there first with four dots over it looks like a footprint for a moment.
internal fun openHands(): Mark {
    fun bothHands(part: (mirrored: Boolean) -> MarkPart) = listOf(part(false), part(true))
    fun p(mirrored: Boolean, x: Float, y: Float) = at(if (mirrored) MARK_FRAME - x else x, y)
    fun finger(fromX: Float, fromY: Float, toX: Float, toY: Float) = bothHands { mirrored ->
        MarkPart(line(p(mirrored, fromX, fromY), p(mirrored, toX, toY)), MarkTone.Body, stroke = 6.8f)
    }
    return Mark(
        finger(19.5f, 63f, 11.5f, 52f) + finger(26.5f, 60f, 20f, 44f) + finger(34f, 59f, 31.5f, 40f) + finger(41.5f, 60f, 41.5f, 43f) +
            bothHands { MarkPart(line(p(it, 39.5f, 80f), p(it, 39.5f, 67f)), MarkTone.Body, stroke = 20f) } +
            // The flame stands in the gap between the inner fingers: a faint glow with a strong core, the same two-leaf flame as the lantern's.
            listOf(
                MarkPart(leaf(at(50f, 40f), at(50f, 8f), 12f), MarkTone.Faint, wake = Wake.Flicker, pivot = at(50f, 40f)),
                MarkPart(leaf(at(50f, 40f), at(50f, 20f), 6.4f), MarkTone.Strong, wake = Wake.Flicker, pivot = at(50f, 40f)),
            ),
    )
}

// Rain on water: a drop and the rings it makes where it lands, each wider and fainter than the one before.
internal fun rain(): Mark {
    val drop = Path().apply {
        moveTo(50f, 8f)
        cubicTo(50f, 8f, 31f, 32f, 31f, 48f)
        // The round belly: the lower half of a circle, from the left side to the right.
        arcTo(Rect(at(50f, 48f), 19f), 180f, -180f, forceMoveTo = false)
        cubicTo(69f, 32f, 50f, 8f, 50f, 8f)
        close()
    }
    val landing = at(50f, 80f)
    return Mark(
        listOf(
            // The drop lifts and falls back when the emblem wakes, its highlight with it, and the rings spread from the inside out.
            MarkPart(drop, MarkTone.Strong, wake = Wake.Fall),
            MarkPart(curve(at(40f, 41f), at(37.5f, 48f), at(41.5f, 56f)), MarkTone.Faint, stroke = 2.4f, wake = Wake.Fall),
            MarkPart(ellipse(landing, 11f, 3.4f), MarkTone.Strong, stroke = 2f, wake = Wake.Spread),
            MarkPart(ellipse(landing, 25f, 7.5f), MarkTone.Body, stroke = 1.9f, wake = Wake.Spread),
            MarkPart(ellipse(landing, 40f, 11.5f), MarkTone.Faint, stroke = 1.7f, wake = Wake.Spread),
        ),
    )
}

// A lantern with a flame: a ring and a cap on top, a six-sided body of glass with a glow round the flame, and a foot. A light that shows the way.
internal fun lantern(): Mark {
    fun body() = polygon(35f to 36f, 65f to 36f, 72f to 54f, 65f to 74f, 35f to 74f, 28f to 54f)
    val cap = Path().apply {
        moveTo(35f, 32f)
        cubicTo(40f, 25f, 47f, 19f, 50f, 15f)
        cubicTo(53f, 19f, 60f, 25f, 65f, 32f)
        close()
    }
    return Mark(
        listOf(
            MarkPart(circle(at(50f, 8f), 3.4f), MarkTone.Strong, stroke = 2f),
            MarkPart(line(at(50f, 11.4f), at(50f, 17f)), MarkTone.Strong, stroke = 2f),
            MarkPart(cap, MarkTone.Shade),
            MarkPart(polygon(33f to 32f, 67f to 32f, 65f to 36f, 35f to 36f), MarkTone.Strong),
            MarkPart(body(), MarkTone.Faint),
            MarkPart(circle(at(50f, 57f), 14f), MarkTone.Shade),
            MarkPart(body(), MarkTone.Body, stroke = 2.2f),
            MarkPart(curve(at(43f, 37f), at(41f, 56f), at(43f, 73f)), MarkTone.Faint, stroke = 1.4f),
            MarkPart(curve(at(57f, 37f), at(59f, 56f), at(57f, 73f)), MarkTone.Faint, stroke = 1.4f),
            MarkPart(leaf(at(50f, 71f), at(50f, 44f), 9.5f), MarkTone.Strong, wake = Wake.Flicker, pivot = at(50f, 71f)),
            MarkPart(leaf(at(50f, 71f), at(50f, 56f), 4f), MarkTone.Faint, wake = Wake.Flicker, pivot = at(50f, 71f)),
            MarkPart(polygon(35f to 74f, 65f to 74f, 61f to 80f, 39f to 80f), MarkTone.Shade),
            MarkPart(polygon(44f to 80f, 56f to 80f, 54f to 86f, 46f to 86f), MarkTone.Strong),
        ),
    )
}

// The sun at the edge of the day: a half sun on the horizon line with a ring and seven rays round it, and two dunes below the line.
internal fun horizon(): Mark {
    val sun = at(50f, 66f)
    fun ray(degrees: Float): MarkPart {
        val radians = degrees * PI.toFloat() / 180f
        val outward = Offset(cos(radians), sin(radians))
        // The rays swell one after another round the sun when the emblem wakes.
        return MarkPart(line(sun + outward * 24f, sun + outward * 29f), MarkTone.Body, stroke = 2f, wake = Wake.Shine)
    }
    // The land ends in rounded corners: a hard right angle at the foot of each dune cut the picture like a frame.
    val farDune = Path().apply {
        moveTo(8f, 76f)
        quadraticTo(30f, 68f, 50f, 76f)
        quadraticTo(70f, 84f, 92f, 74f)
        lineTo(92f, 84f)
        quadraticTo(92f, 90f, 86f, 90f)
        lineTo(14f, 90f)
        quadraticTo(8f, 90f, 8f, 84f)
        close()
    }
    val nearDune = Path().apply {
        moveTo(8f, 84f)
        quadraticTo(34f, 76f, 58f, 84f)
        quadraticTo(82f, 92f, 92f, 82f)
        lineTo(92f, 88f)
        quadraticTo(92f, 94f, 86f, 94f)
        lineTo(14f, 94f)
        quadraticTo(8f, 94f, 8f, 88f)
        close()
    }
    return Mark(
        listOf(
            MarkPart(line(at(8f, 66f), at(92f, 66f)), MarkTone.Shade, stroke = 2.2f),
            MarkPart(arc(sun, 16f, 180f, 180f), MarkTone.Strong),
            MarkPart(arc(sun, 20f, 180f, 180f), MarkTone.Body, stroke = 2f),
            MarkPart(arc(sun, 32f, 180f, 180f), MarkTone.Faint, stroke = 1.6f),
        ) + (0 until 7).map { ray(205f + it * 21.7f) } + listOf(
            MarkPart(farDune, MarkTone.Faint),
            MarkPart(nearDune, MarkTone.Shade),
        ),
    )
}
