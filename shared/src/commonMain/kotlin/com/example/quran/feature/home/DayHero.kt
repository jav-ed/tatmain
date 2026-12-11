package com.example.quran.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

// The figure of the day is the one big thing of the home, a little larger than the figure of the next prayer on the prayer times page (the same face and the same tabular figures).
private val FIGURE_SIZE = 96.sp
private val FIGURE_LINE = 100.sp

/**
 * The day on the home: the figure of the date of the calendar the reader put first, large, the month and its year under it, and quietly the weekday and the date of the other calendar. The ink is the
 * picture's own, chosen for what is behind it. The figure, the month and the year are one date, so a screen reader gets the day as one sentence and not as three pieces of text.
 */
@Composable
internal fun DayHero(day: DateLines, ink: Color, quiet: Color, modifier: Modifier = Modifier) {
    val typography = QuranTheme.typography
    Column(modifier.clearAndSetSemantics { contentDescription = spoken(day) }, horizontalAlignment = Alignment.CenterHorizontally) {
        QuranText(day.leadDay, typography.display.copy(fontSize = FIGURE_SIZE, lineHeight = FIGURE_LINE), color = ink)
        QuranText(day.leadRest, typography.entry, color = ink, textAlign = TextAlign.Center)
        QuranText(listOfNotNull(day.weekday, day.other).joinToString(" · "), typography.caption, color = quiet, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Spacing.s))
    }
}

// "10 Jumada al-Ula 1448, Wednesday, 21 October": commas where the line on the screen has a dot, which a screen reader would say aloud.
internal fun spoken(day: DateLines): String = listOfNotNull(day.lead, day.weekday, day.other).joinToString(", ")
