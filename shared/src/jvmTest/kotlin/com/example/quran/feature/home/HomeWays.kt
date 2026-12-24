package com.example.quran.feature.home

import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp

/** A slide of the home, the swipe that takes its view back, and a text that only that view shows. */
internal class Way(val marker: String, val out: TouchInjectionScope.() -> Unit, val back: TouchInjectionScope.() -> Unit)

/** The four slides of a home with the standard choices, in the order up, right, left, down: the prayer times, the Quran, the calendar and all features. */
internal fun homeWays(): List<Way> = listOf(
    Way("Prayer times", { swipeUp() }, { swipeDown() }),
    Way("All surahs", { swipeRight() }, { swipeLeft() }),
    // Over the days a sideways finger turns the month, so the way back starts on the night sky above them.
    Way("Calendar", { swipeLeft() }, { swipe(Offset(left, height * 0.15f), Offset(right, height * 0.15f)) }),
    Way("Overview", { swipeDown() }, { swipeUp() }),
)
