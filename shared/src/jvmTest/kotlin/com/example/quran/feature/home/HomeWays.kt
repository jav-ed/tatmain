package com.example.quran.feature.home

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
    Way("Start reading", { swipeRight() }, { swipeLeft() }),
    Way("Coming days", { swipeLeft() }, { swipeRight() }),
    Way("All features", { swipeDown() }, { swipeUp() }),
)
