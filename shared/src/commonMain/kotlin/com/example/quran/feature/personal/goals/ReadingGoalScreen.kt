package com.example.quran.feature.personal.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.RemoveWithConfirm
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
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
    PageScaffold(title = "Reading goal", onBack = onBack) {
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
            GoalHero("Alhamdulillah, you read the whole Quran with this goal. May Allah put baraka in it.", primary = "Start a new goal", onPrimary = { changing = true })
            Progress(plan)
            return@PageScaffold
        }
        GoalHero(
            headline = portionHeadline(next, metadata),
            primary = if (plan.todayDone) "I read another portion" else "I read this portion",
            onPrimary = { onMarkDay(today, plan.doneToday + next.count) },
            label = "Today's portion",
            line = portionLine(next),
            note = if (plan.todayDone) "Mashallah, today's portion is done." else null,
            secondary = "Open in the reader",
            onSecondary = { onOpenReader(next.first) },
        )
        Progress(plan)
        plan.finishDay?.let { QuranText("At this pace you inshallah finish on ${dateText(it)}.", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary) }
        WeekMarks(weekOf(today, weekStart, goal.ayahsPerDay, days), Modifier.padding(top = Spacing.xs))
        Column(Modifier.padding(top = Spacing.s)) {
            if (plan.doneToday > 0) {
                QuietAction("Take today's marks back", QuranTheme.colors.accent, onClick = { onMarkDay(today, 0) })
                HairlineDivider()
            }
            QuietAction("Change the goal", QuranTheme.colors.accent, onClick = { changing = true })
            HairlineDivider()
            RemoveWithConfirm(
                description = "Stop this goal",
                question = "Stop this goal? Your marks go with it.",
                onConfirm = onStop,
                modifier = Modifier.fillMaxWidth().heightIn(min = ACTION_HEIGHT),
                trigger = { ask -> QuietAction("Stop this goal", QuranTheme.colors.textSecondary, onClick = ask) },
            )
        }
    }
}

// One of the plain lines at the foot of the page: only words, the two that change the goal in the accent and the one that ends it in the quiet color.
@Composable
private fun QuietAction(label: String, color: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = ACTION_HEIGHT).clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        QuranText(label, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

/** How far the reader is: the number of ayat in the voice of the app, the rest in words beside it, and a thin bar under them. */
@Composable
private fun Progress(plan: ReadingPlan) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // From large text the words after the number do not fit its line: they wrapped to a line of their own that kept the tall line height of the number ("ayat · 3 percent" far under "240 of 6,236").
    // The number then keeps "of" and the total, and the rest is a line of its own in the normal line height.
    val large = isLargeText()
    Column(Modifier.padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(
            text = buildAnnotatedString {
                withStyle(typography.figure.toSpanStyle().copy(fontSize = FIGURE_SIZE, color = colors.accent)) { append(withThousands(plan.doneAyahs)) }
                withStyle(SpanStyle(color = colors.textSecondary)) { append(if (large) " of ${withThousands(plan.total)}" else " of ${withThousands(plan.total)} ayat · ${plan.percent} percent") }
            },
            style = typography.body.copy(lineHeight = FIGURE_LINE),
        )
        if (large) QuranText("ayat · ${plan.percent} percent", typography.body, color = colors.textSecondary)
        Box(Modifier.fillMaxWidth().height(BAR_HEIGHT).clip(RoundedCornerShape(BAR_HEIGHT / 2)).background(colors.divider)) {
            Box(Modifier.fillMaxWidth(plan.doneAyahs.toFloat() / plan.total).fillMaxHeight().background(colors.ornament))
        }
    }
}

/** The headline of a portion: the name of the surah when it is inside one ("Al-Baqara"), "Al-Baqara 2:255 to Aal-i-Imraan 3:20" across two. Which ayat is [portionLine]. */
internal fun portionHeadline(portion: Portion, metadata: QuranMetadata): String {
    val first = metadata.surah(portion.first.surah).transliteratedName
    if (portion.first.surah == portion.last.surah) return first
    return "$first ${portion.first} to ${metadata.surah(portion.last.surah).transliteratedName} ${portion.last}"
}

/** What stands under the headline: "Ayat 1 to 201 · 201 ayat" inside one surah, "Ayah 255" for one ayah, only how many across two surahs (the ayat are in the headline then). */
internal fun portionLine(portion: Portion): String {
    val count = "${portion.count} ${if (portion.count == 1) "ayah" else "ayat"}"
    return when {
        portion.count == 1 -> "Ayah ${portion.first.ayah}"
        portion.first.surah == portion.last.surah -> "Ayat ${portion.first.ayah} to ${portion.last.ayah} · $count"
        else -> count
    }
}

private val ACTION_HEIGHT = 56.dp
private val BAR_HEIGHT = 6.dp
private val FIGURE_SIZE = 44.sp
private val FIGURE_LINE = 52.sp
