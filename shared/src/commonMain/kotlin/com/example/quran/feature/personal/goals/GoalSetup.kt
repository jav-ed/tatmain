package com.example.quran.feature.personal.goals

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.ChoiceStrip
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalGoalText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

private val FINISH_IN_DAYS get() = listOf(30 to PersonalGoalText.inDays(30), 60 to PersonalGoalText.inDays(60), 90 to PersonalGoalText.inDays(90), 365 to PersonalGoalText.aYear)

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
    // Keep both drafts when switching methods. Only the resulting daily amount is saved.
    var daily by rememberSaveable { mutableStateOf(false) }
    var days by rememberSaveable { mutableStateOf(FINISH_IN_DAYS.first().first) }
    var stepIndex by rememberSaveable { mutableStateOf(AYAHS_PER_DAY_STEPS.indexOf(10)) }
    var fromHere by rememberSaveable { mutableStateOf(false) }
    val perDay = if (daily) AYAHS_PER_DAY_STEPS[stepIndex] else ayahsPerDayToFinishIn(days, numbering.total)

    GoalIntroduction()
    SegmentedTabs(
        listOf(PersonalGoalText.duration, PersonalGoalText.dailyAmount),
        selected = if (daily) 1 else 0,
        onSelect = { daily = it == 1 },
    )
    if (!daily) {
        ChoiceStrip(
            FINISH_IN_DAYS.map { it.second },
            selected = FINISH_IN_DAYS.indexOfFirst { it.first == days },
            onSelect = { days = FINISH_IN_DAYS[it].first },
        )
    }
    DailyPortion(
        count = perDay,
        adjustable = daily,
        canDecrease = stepIndex > 0,
        canIncrease = stepIndex < AYAHS_PER_DAY_STEPS.lastIndex,
        onDecrease = { stepIndex = (stepIndex - 1).coerceAtLeast(0) },
        onIncrease = { stepIndex = (stepIndex + 1).coerceAtMost(AYAHS_PER_DAY_STEPS.lastIndex) },
    )
    // With no place to start from there is nothing to choose: the goal begins at the first ayah, and a choice of one name would only be a question with one answer.
    if (position != null) {
        Column {
            SectionLabel(PersonalGoalText.whereToStart)
            SegmentedTabs(listOf(PersonalGoalText.fromBeginning, PersonalGoalText.fromHere), modifier = Modifier.padding(top = Spacing.s), selected = if (fromHere) 1 else 0, onSelect = { fromHere = it == 1 })
        }
        if (fromHere) QuranText(SharedPlacesText.surahAyah(metadata.surah(position.surah).transliteratedName, position.ayah), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
    if (hasGoal) QuranText(PersonalGoalText.clearsProgress, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    PrimaryButton(PersonalGoalText.start, modifier = Modifier.fillMaxWidth(), onClick = { onStart(perDay, if (fromHere && position != null) numbering.indexOf(position) else 0) })
    if (hasGoal) TextButton(SharedActionsText.cancel, onClick = onCancel, modifier = Modifier.fillMaxWidth())
}

// The small gold line over a group of choices, as on the pages of the calendar and the prayer settings.
@Composable
private fun SectionLabel(text: String) {
    QuranText(text, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
}

@Composable
private fun GoalIntroduction() {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    Column(
        Modifier.fillMaxWidth().padding(bottom = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        // Use the same horizon and palette as the rest of the app. It carries no progress information.
        EmblemMark(EmblemKind.Horizon, Spacing.xxl * 2, colors.background, ornament = colors.ornament)
        NoWidowText(PersonalGoalText.ownPace, type.title, textAlign = TextAlign.Center)
        NoWidowText(
            PersonalGoalText.ownPaceLine,
            type.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
