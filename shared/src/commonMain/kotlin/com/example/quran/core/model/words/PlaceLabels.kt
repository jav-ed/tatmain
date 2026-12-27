package com.example.quran.core.model.words

import com.example.quran.core.language.words.SharedPlacesText

// What a hizb quarter says after the hizb number: the first quarter is the hizb itself.
private val QUARTER_SUFFIX = listOf("", " · ¼", " · ½", " · ¾")

/**
 * The name of the hizb quarter at [index] (counted from 0, 240 of them): "Hizb 5" for the first quarter of the fifth hizb,
 * then "Hizb 5 · ¼", "Hizb 5 · ½" and "Hizb 5 · ¾". Our own words and numbers, made from the count.
 */
fun hizbQuarterLabel(index: Int): String {
    require(index >= 0) { "A hizb quarter is counted from 0, got $index" }
    return SharedPlacesText.hizbNumber(index / 4 + 1, QUARTER_SUFFIX[index % 4])
}
