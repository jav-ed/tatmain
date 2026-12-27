package com.example.quran.feature.personal.goals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.RemoveWithConfirm
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalGoalText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.personal.ReadingGoal

/**
 * The reading goal (feature P6), a gentle one: a portion of ayat a day, walked through the Quran in order. There is no reminder, no streak and no
 * red: the reader reads, comes back and marks the portion as read, and the page shows how far they are and, at this pace, when the plan inshallah ends.
 * A day not marked costs nothing. [today] says which day it is now, [weekStart] which day the week row begins on, [dateText] how a day is written. [position] is where the reader is
 * reading, for starting from there. Only places, numbers and dates are shown here, never the text of an ayah.
 */
@Composable
fun ReadingGoalScreen(
    metadata: QuranMetadata,
    goal: ReadingGoal?,
    days: Map<Long, Int>,
    position: AyahRef?,
    today: Long,
    weekStart: WeekStart,
    /** Writes a day (the days since 1970-01-01 of [today]) as a date, in the calendar the reader put first with the other one beside it. */
    dateText: (day: Long) -> String,
    /** Starts a goal of this many ayat a day, from the ayah with this number (0 is the first of the Quran), in place of any goal there was. */
    onStart: (ayahsPerDay: Int, startIndex: Int) -> Unit,
    onStop: () -> Unit,
    /** Sets the ayat marked as read on a day. */
    onMarkDay: (day: Long, ayahs: Int) -> Unit,
    onOpenReader: (AyahRef) -> Unit,
    onBack: () -> Unit,
    /** Whether a day or a goal that the reader finishes here is answered by the celebration (the option in the menu). */
    celebrate: Boolean = false,
) {
    val numbering = remember(metadata) { AyahNumbering(metadata) }
    var changing by rememberSaveable { mutableStateOf(false) }
    PageScaffold(title = SharedPagesText.readingGoal, onBack = onBack) {
        if (goal == null || changing) {
            GoalSetup(numbering, metadata, position, hasGoal = goal != null, onCancel = { changing = false }) { perDay, start ->
                onStart(perDay, start)
                changing = false
            }
            return@PageScaffold
        }
        val plan = ReadingPlan(goal, days, numbering, today)
        val next = plan.next
        val celebrating = rememberCelebrating(celebrate, plan.todayDone || plan.finished)
        if (celebrating) DayCelebration()
        if (next == null) {
            GoalHero(PersonalGoalText.finished, primary = PersonalGoalText.startNew, onPrimary = { changing = true })
            GoalProgress(plan, numbering, metadata)
            return@PageScaffold
        }
        GoalHero(
            headline = portionHeadline(next, metadata),
            primary = if (plan.todayDone) PersonalGoalText.readAnother else PersonalGoalText.readThis,
            onPrimary = { onMarkDay(today, plan.doneToday + next.count) },
            label = PersonalGoalText.todaysPortion,
            line = portionLine(next),
            note = if (plan.todayDone) PersonalGoalText.done else null,
            secondary = SharedActionsText.openInReader,
            onSecondary = { onOpenReader(next.first) },
        )
        GoalProgress(plan, numbering, metadata)
        plan.finishDay?.let { QuranText(PersonalGoalText.finishOn(dateText(it)), QuranTheme.typography.body, color = QuranTheme.colors.textSecondary) }
        WeekMarks(weekOf(today, weekStart, goal.ayahsPerDay, days), Modifier.padding(top = Spacing.xs))
        Column(Modifier.padding(top = Spacing.s)) {
            if (plan.doneToday > 0) {
                QuietAction(PersonalGoalText.takeBack, QuranTheme.colors.accent, onClick = { onMarkDay(today, 0) })
                HairlineDivider()
            }
            QuietAction(PersonalGoalText.change, QuranTheme.colors.accent, onClick = { changing = true })
            HairlineDivider()
            RemoveWithConfirm(
                description = PersonalGoalText.stop,
                question = PersonalGoalText.stopAsk,
                onConfirm = onStop,
                action = PersonalGoalText.stopIt,
                modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight),
                trigger = { ask -> QuietAction(PersonalGoalText.stop, QuranTheme.colors.textSecondary, onClick = ask) },
            )
        }
    }
}

// One of the plain lines at the foot of the page: only words, the two that change the goal in the accent and the one that ends it in the quiet color.
@Composable
private fun QuietAction(label: String, color: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight).clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        QuranText(label, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

/** The headline of a portion: the name of the surah when it is inside one ("Al-Baqara"), "Al-Baqara 2:255 to Aal-i-Imraan 3:20" across two. Which ayat is [portionLine]. */
internal fun portionHeadline(portion: Portion, metadata: QuranMetadata): String {
    val first = metadata.surah(portion.first.surah).transliteratedName
    if (portion.first.surah == portion.last.surah) return first
    return SharedPlacesText.range(first + " " + portion.first, metadata.surah(portion.last.surah).transliteratedName + " " + portion.last)
}

/** What stands under the headline: "Ayat 1 to 201 · 201 ayat" inside one surah, "Ayah 255" for one ayah, only how many across two surahs (the ayat are in the headline then). */
internal fun portionLine(portion: Portion): String {
    val count = SharedPlacesText.ayatCount(portion.count)
    return when {
        portion.count == 1 -> SharedPlacesText.ayah(portion.first.ayah)
        portion.first.surah == portion.last.surah -> SharedPlacesText.ayat(portion.first.ayah, portion.last.ayah) + " · " + count
        else -> count
    }
}
