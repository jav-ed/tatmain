package com.example.quran.core.design.components.loading

/**
 * Where a row of something that can be fetched stands, as plain values, so the same row serves the downloads, the prayer methods and whatever comes. A row has no glyph in front of its name:
 * what is going on is said by its line (the step and the numbers), its thin line of progress and its one word ("Get", "Pause", "Continue", "Try again"), and only what is here is marked,
 * with a tick at the end of the row (N11, 2026-10-22: a glyph and a word said "get" twice on every row).
 */
sealed interface MarkKind {
    /** Not here yet, the reader may get it. */
    data object Offer : MarkKind

    /** In the queue. */
    data object Waiting : MarkKind

    /** Working: [progress] is a part of 1, or null when the work has no size. */
    data class Busy(val progress: Float?) : MarkKind

    /** Stopped, can be continued. */
    data object Paused : MarkKind

    /** Here, in place: the row shows a tick. */
    data object Done : MarkKind

    /** Did not work, can be tried again. */
    data object Failed : MarkKind
}
