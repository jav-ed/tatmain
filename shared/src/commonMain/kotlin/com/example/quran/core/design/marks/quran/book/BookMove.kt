package com.example.quran.core.design.marks.quran.book

import kotlin.math.exp
import kotlin.math.sin

internal const val BOOK_TOTAL_SECONDS = 4.52f

/** Seconds from the first frame after the optional pause. The two leaves trail the rigid cover independently. */
internal class BookPose(seconds: Float) {
    val time = seconds.coerceIn(0f, BOOK_TOTAL_SECONDS)
    val cover = smooth(.56f, 2.24f, time)
    val firstLeaf = smooth(1.26f, 2.63f, time)
    val secondLeaf = smooth(1.59f, 3.07f, time)
    val shift = 26f * (1f - smooth(.65f, 2.11f, time))
    val settle =
        if (time <= 2.1f || time >= 3.1f) 0f else exp(-7f * (time - 2.1f)) * sin(13f * (time - 2.1f))
    val ribbon = smooth(2.96f, 3.8f, time)
}

internal fun smooth(start: Float, end: Float, time: Float): Float {
    val x = ((time - start) / (end - start)).coerceIn(0f, 1f)
    return x * x * (3 - 2 * x)
}
