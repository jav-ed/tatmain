package com.example.quran.core.model.words

// What a hizb quarter says after the hizb number: the first quarter is the hizb itself.
private val QUARTER_SUFFIX = listOf("", " · ¼", " · ½", " · ¾")

/**
 * The name of the hizb quarter at [index] (counted from 0, 240 of them): "Hizb 5" for the first quarter of the fifth hizb,
 * then "Hizb 5 · ¼", "Hizb 5 · ½" and "Hizb 5 · ¾". Our own words and numbers, made from the count.
 */
fun hizbQuarterLabel(index: Int): String {
    require(index >= 0) { "A hizb quarter is counted from 0, got $index" }
    return "Hizb ${index / 4 + 1}${QUARTER_SUFFIX[index % 4]}"
}

/** The number written as a short ordinal in English: 1st, 2nd, 3rd, 4th, 11th, 21st and so on. */
fun Int.ordinal(): String {
    require(this >= 0) { "Only non-negative numbers have an ordinal, got $this" }
    val suffix = when {
        this % 100 in 11..13 -> "th"
        this % 10 == 1 -> "st"
        this % 10 == 2 -> "nd"
        this % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$this$suffix"
}
