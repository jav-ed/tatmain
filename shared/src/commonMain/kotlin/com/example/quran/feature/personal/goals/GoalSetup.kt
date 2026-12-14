package com.example.quran.feature.personal.goals

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Stepper
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

// The choices for how long to take: a number of days for the whole Quran, or a number of ayat a day of the reader's own.
private const val OWN = 0
private val FINISH_IN_DAYS = listOf(30 to "30 days", 60 to "60 days", 90 to "90 days", 365 to "A year")

/** Choosing a goal: how long to take, where to start, and the button that begins it. It is the page until a goal exists, and the page of Change the goal. */
@Composable
internal fun ColumnScope.GoalSetup(
    numbering: AyahNumbering,
    metadata: QuranMetadata,
    position: AyahRef?,
    hasGoal: Boolean,
    onCancel: () -> Unit,
    onStart: (ayahsPerDay: Int, startIndex: Int) -> Unit,
) {
    var days by rememberSaveable { mutableStateOf(30) }
    var stepIndex by rememberSaveable { mutableStateOf(AYAHS_PER_DAY_STEPS.indexOf(10)) }
    var fromHere by rememberSaveable { mutableStateOf(false) }
    val perDay = if (days == OWN) AYAHS_PER_DAY_STEPS[stepIndex] else ayahsPerDayToFinishIn(days, numbering.total)

    // The first thing a reader meets is the promise: gentle, with no reminder and no streak. It is on the card of the page, like today's portion once a goal exists.
    PageCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText("A gentle goal", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
            QuranText("A portion of ayat a day, in the order of the Quran.", QuranTheme.typography.entry)
            QuranText(
                "There is no reminder and no streak. You read when you can, and mark the portion as read when you have.",
                QuranTheme.typography.caption,
                color = QuranTheme.colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
    // The names in one line with the chosen one underlined: as chips the five wrapped into two lines and left a pair alone on the second (changed 2026-10-22). Five names
    // is what a phone of 360 dp holds in one line, so the longest, "A year", is short on purpose. The label and its names are one group, with no page gap between them.
    val durations = FINISH_IN_DAYS.map { it.first } + OWN
    Column {
        SectionLabel("How long to take")
        UnderlineTabs(FINISH_IN_DAYS.map { it.second } + "My own", selected = durations.indexOf(days), onSelect = { days = durations[it] })
    }
    if (days == OWN) {
        Stepper(
            valueText = "$perDay ${if (perDay == 1) "ayah" else "ayat"} a day",
            onDecrease = { stepIndex = (stepIndex - 1).coerceAtLeast(0) },
            onIncrease = { stepIndex = (stepIndex + 1).coerceAtMost(AYAHS_PER_DAY_STEPS.lastIndex) },
            canDecrease = stepIndex > 0,
            canIncrease = stepIndex < AYAHS_PER_DAY_STEPS.lastIndex,
            atStart = true,
        )
    } else {
        // The number of ayat in the voice of the app, the rest in words beside it: the one figure the choice is about.
        QuranText(
            text = buildAnnotatedString {
                withStyle(QuranTheme.typography.figure.toSpanStyle().copy(fontSize = FIGURE_SIZE, color = QuranTheme.colors.accent)) { append("$perDay") }
                withStyle(SpanStyle(color = QuranTheme.colors.textSecondary)) { append(" ayat a day.") }
            },
            style = QuranTheme.typography.body.copy(lineHeight = FIGURE_LINE),
        )
    }
    // With no place to start from there is nothing to choose: the goal begins at the first ayah, and a choice of one name would only be a question with one answer.
    if (position != null) {
        Column {
            SectionLabel("Where to start")
            SegmentedTabs(listOf("From the beginning", "From where I am"), modifier = Modifier.padding(top = Spacing.s), selected = if (fromHere) 1 else 0, onSelect = { fromHere = it == 1 })
        }
        if (fromHere) QuranText("${metadata.surah(position.surah).transliteratedName} · ayah ${position.ayah}", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
    if (hasGoal) QuranText("A new goal begins a fresh count: the marks of the goal you have now are cleared.", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    PrimaryButton("Start this goal", modifier = Modifier.fillMaxWidth(), onClick = { onStart(perDay, if (fromHere && position != null) numbering.indexOf(position) else 0) })
    if (hasGoal) TextButton("Cancel", onClick = onCancel, modifier = Modifier.fillMaxWidth())
}

// The small gold line over a group of choices, as on the pages of the calendar and the prayer settings.
@Composable
private fun SectionLabel(text: String) {
    QuranText(text, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
}

private val FIGURE_SIZE = 36.sp
private val FIGURE_LINE = 44.sp
