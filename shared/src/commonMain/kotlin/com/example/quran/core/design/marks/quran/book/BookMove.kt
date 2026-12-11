package com.example.quran.core.design.marks.quran.book

import androidx.compose.animation.core.CubicBezierEasing

/*
 * The move of the book, as `ink_Book.css` of the Rishta Web site has it, counted in steps of a twelfth of a second. The pen draws the closed book (2.2 s), then the cover swings over the spine in 14 steps
 * while the book slides to the left, the faces of the cover swap when it is edge-on, the book sinks a little as the cover lands (steps 15 to 19), the nine lines are written from the right end to the
 * left, one after the other, each with a soft tint that runs under it (from step 11, two steps apart), and the ribbon drops (steps 24 to 30). This file is only the numbers: [bookPoseAt] says where every
 * part is at a moment, so a picture of any moment is the same, and the drawing (BookDraw.kt) follows it.
 */

private const val STEP = 1f / 12f
private const val DASH_START = 1.05f

/** How long the pen takes to draw the closed book (`--ink-draw` of the book). */
internal const val BOOK_PEN_SECONDS = 2.2f
private const val FILL_START = 0.55f
private const val FILL_LENGTH = 0.5f

private const val SWING_START = 1
private const val SWING_STEPS = 14
private const val THUMP_START = 15
private const val THUMP_STEPS = 4
private const val WRITE_START = 11
private const val WRITE_EVERY = 2
private const val WRITE_STEPS = 5
private const val LIGHT_STEPS = 10
private const val RIBBON_START = 24
private const val RIBBON_STEPS = 6
internal const val BOOK_LINE_COUNT = 9

/** The seconds from the start until the last of the move has ended: the pen, then the last line's tint has faded. */
internal const val BOOK_TOTAL_SECONDS = BOOK_PEN_SECONDS + (WRITE_START + WRITE_EVERY * (BOOK_LINE_COUNT - 1) + LIGHT_STEPS) * STEP

// The keyframes of the CSS, evenly spaced from 0 to 100 %, blended linearly (the CSS says `linear` for all of them but the pen).
private val SWING = floatArrayOf(1f, 0.999f, 0.988f, 0.942f, 0.830f, 0.630f, 0.342f, 0f, -0.342f, -0.630f, -0.830f, -0.942f, -0.988f, -0.999f, -1f)
private val SLIDE = floatArrayOf(24f, 23.7f, 22.8f, 21.4f, 19.5f, 17.2f, 14.7f, 12f, 9.3f, 6.8f, 4.5f, 2.6f, 1.2f, 0.3f, 0f)
private val THUMP = floatArrayOf(0f, 1.8f, 0.9f, 0.3f, 0f)
private val LIGHT_WIDTH = floatArrayOf(0f, 0.35f, 0.7f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f)
private val LIGHT_OPACITY = floatArrayOf(0f, 1f, 1f, 1f, 1f, 1f, 0.85f, 0.6f, 0.35f, 0.15f, 0f)
private val DROP = floatArrayOf(0f, 0.28f, 0.6f, 0.85f, 1.04f, 1f, 1f)

private val PEN_EASE = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private val FILL_EASE = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/** Where every part of the book is at one moment. */
internal class BookPose(
    /** How much of every line of the closed book the pen has drawn, 0 to 1 of its length (eased). */
    val pen: Float,
    /** The opacity of the fills (cloth, page, small gold shapes), which come in behind the pen. */
    val fill: Float,
    /** The cover's width as a factor about the spine: 1 closed, 0 edge-on, -1 lying open on the right. */
    val swing: Float,
    /** How far the whole book is to the right of its place, in units: it starts in the middle of its box and slides to the left. */
    val slide: Float,
    /** How far the book has sunk as the cover lands, in units. */
    val thump: Float,
    val outsideShown: Boolean,
    /** The page, the lines and the inside of the cover: what the cover hid, once it has passed over the spine. */
    val openShown: Boolean,
    /** For each line, how much of it is written (from its right end), 0 to 1 of its length. */
    val written: FloatArray,
    val tintWidth: FloatArray,
    val tintOpacity: FloatArray,
    /** The ribbon's length as a factor of its own, hanging from the gutter. */
    val ribbon: Float,
)

/** The pose at [seconds] after the pen began; at and after [BOOK_TOTAL_SECONDS] it is the finished picture, the open book at its first page. */
internal fun bookPoseAt(seconds: Float): BookPose {
    val lead = BOOK_PEN_SECONDS
    val swing = share(seconds, lead + SWING_START * STEP, SWING_STEPS * STEP)
    val written = FloatArray(BOOK_LINE_COUNT)
    val tintWidth = FloatArray(BOOK_LINE_COUNT)
    val tintOpacity = FloatArray(BOOK_LINE_COUNT)
    for (line in 0 until BOOK_LINE_COUNT) {
        val start = lead + (WRITE_START + line * WRITE_EVERY) * STEP
        written[line] = drawn(share(seconds, start, WRITE_STEPS * STEP))
        val light = share(seconds, start, LIGHT_STEPS * STEP)
        tintWidth[line] = blend(LIGHT_WIDTH, light)
        tintOpacity[line] = blend(LIGHT_OPACITY, light)
    }
    return BookPose(
        pen = drawn(PEN_EASE.transform(share(seconds, 0f, BOOK_PEN_SECONDS))),
        fill = FILL_EASE.transform(share(seconds, BOOK_PEN_SECONDS * FILL_START, BOOK_PEN_SECONDS * FILL_LENGTH)),
        swing = blend(SWING, swing),
        slide = blend(SLIDE, swing),
        thump = blend(THUMP, share(seconds, lead + THUMP_START * STEP, THUMP_STEPS * STEP)),
        // The faces swap at one instant, when the cover is edge-on, and are not blended.
        outsideShown = swing < 0.5f,
        openShown = swing >= 0.5f,
        written = written,
        tintWidth = tintWidth,
        tintOpacity = tintOpacity,
        ribbon = blend(DROP, share(seconds, lead + RIBBON_START * STEP, RIBBON_STEPS * STEP)),
    )
}

/**
 * How much of a line shows at [progress] of its pen or its writing. The web moves the start of a dash from 1.05 (past the end, so that not even its round cap shows) to 0, so a line has nothing
 * to show until a twentieth of the way through, and all of it at the end.
 */
private fun drawn(progress: Float): Float = (DASH_START * progress - (DASH_START - 1f)).coerceIn(0f, 1f)

/** How far [seconds] is through the span that starts at [start] and lasts [length], held at 0 before it and at 1 after it. */
private fun share(seconds: Float, start: Float, length: Float): Float = ((seconds - start) / length).coerceIn(0f, 1f)

/** The value of [keys] (evenly spaced from 0 to 100 %) at [progress], 0 to 1. */
private fun blend(keys: FloatArray, progress: Float): Float {
    val position = progress * (keys.size - 1)
    val below = position.toInt().coerceAtMost(keys.size - 2)
    return keys[below] + (keys[below + 1] - keys[below]) * (position - below)
}
