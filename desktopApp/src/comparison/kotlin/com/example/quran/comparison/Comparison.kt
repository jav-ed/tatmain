package com.example.quran.comparison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.controls.seek.bar.ValueRuler
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.InterfaceLayoutDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.core.design.typography.typography

fun main(args: Array<String>) {
    val sample = when (args.toList()) {
        emptyList<String>() -> null
        listOf("sizes") -> readingSample()
        else -> error("Expected no arguments for the goal comparison, or 'sizes' for text sizes. Received ${args.toList()}")
    }
    application {
        Window(
            onCloseRequest = ::exitApplication, title = "Tatmain · Compare controls",
            state = rememberWindowState(width = 964.dp, height = 800.dp),
        ) {
            Comparison(remember { ComparisonState() }, toolbar = true, sample = sample)
        }
    }
}

internal enum class Period(val time: String) {
    Morning("7:00 am"), Afternoon("2:00 pm"), Evening("8:00 pm")
}

internal data class Goal(val period: Period = Period.Morning, val minutes: Int = 20, val reminder: Boolean = true)

// Both sides edit the same in-memory example. No actual notifications, settings or personal data.
internal class ComparisonState {
    var settings by mutableStateOf(ReadingSettings())
    var goal by mutableStateOf(Goal())
    var saved by mutableStateOf<Goal?>(null)
    var night by mutableStateOf(false)
    var custom by mutableStateOf(true)
    var still by mutableStateOf(false)

    fun reset() {
        settings = ReadingSettings()
        goal = Goal()
        saved = null
    }
}

@Composable
internal fun Comparison(state: ComparisonState, toolbar: Boolean, sample: TextSample? = null) {
    val type = state.settings.typography()
    QuranTheme(if (state.night) AppTheme.InkNight else AppTheme.Ink, type) {
        CompositionLocalProvider(LocalSystemReducesMotion provides state.still) {
            BoxWithConstraints(Modifier.fillMaxSize().background(QuranTheme.colors.background), contentAlignment = Alignment.TopCenter) {
                val paired = maxWidth >= 740.dp
                Column(Modifier.widthIn(max = 1040.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (toolbar) Tools(state, sizes = sample != null)
                    val panel: @Composable (Boolean, Modifier) -> Unit = { trial, modifier ->
                        if (sample != null) SizeExample(state, sample, trial, modifier)
                        else Example(state, trial, modifier)
                    }
                    if (paired) {
                        // The real settings rows measure their available space and cannot be queried for intrinsic height.
                        val divider = QuranTheme.colors.divider
                        Row(Modifier.fillMaxWidth().drawBehind {
                            drawLine(divider, Offset(center.x, 0f), Offset(center.x, size.height), 1.dp.toPx())
                        }, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            panel(false, Modifier.weight(1f))
                            panel(true, Modifier.weight(1f))
                        }
                    } else {
                        panel(false, Modifier.fillMaxWidth())
                        HairlineDivider()
                        panel(true, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun Tools(state: ComparisonState, sizes: Boolean) {
    FlowRow(
        Modifier.fillMaxWidth().background(QuranTheme.colors.surface).padding(horizontal = Spacing.pageSide, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (sizes) QuranText("Text size", QuranTheme.typography.entry) else UnderlineTabs(
            listOf("Matched", "Custom"), if (state.custom) 1 else 0,
            { state.custom = it == 1 }, Modifier.width(210.dp),
        )
        SwitchRow("Night", state.night, { state.night = it }, Modifier.width(144.dp))
        SwitchRow("Reduce motion", state.still, { state.still = it }, Modifier.width(244.dp))
        TextButton("Reset", state::reset)
    }
    HairlineDivider()
}

@Composable
private fun Example(state: ComparisonState, prototype: Boolean, modifier: Modifier) {
    val c = QuranTheme.colors
    val type = QuranTheme.typography
    val goal = state.goal
    val custom = prototype && state.custom
    val message = "Remind me at ${goal.period.time}"
    val saved = state.saved == goal
    val action = if (saved) "Goal saved" else "Save goal"
    val icon = if (saved) LucideIcons.Check else LucideIcons.ArrowRight
    val side = if (prototype) "prototype" else "current"

    Column(modifier.padding(horizontal = Spacing.xxl, vertical = Spacing.xl)) {
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            QuranText(if (prototype) "Compose Unstyled" else "Tatmain", type.body)
            QuranText(if (!prototype) "Current" else if (custom) "Custom styling" else "Matched styling", type.caption, color = c.textSecondary)
        }
        HairlineDivider(Modifier.padding(top = Spacing.l))
        QuranText("Daily reading", type.title, Modifier.padding(top = Spacing.xl))
        Landscape(goal)
        val changeMinutes: (Int) -> Unit = { state.goal = state.goal.copy(minutes = it) }
        val slider = Modifier.testTag("$side-slider")
        // Keep the English duration scale in the app's direction even in a mirrored preview.
        CompositionLocalProvider(LocalLayoutDirection provides InterfaceLayoutDirection) {
            if (prototype) ValueRuler(goal.minutes, 5..60, "Reading duration", "${goal.minutes} minutes", changeMinutes, slider, graduated = custom)
            else SeekBar({ goal.minutes }, 5, 60, changeMinutes, "Reading duration", { "$it minutes" }, slider.height(48.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (end in listOf("5 min", "60 min")) QuranText(end, type.caption.copy(textDirection = TextDirection.Ltr), color = c.textSecondary)
            }
        }
        QuranText("Time of day", type.label, Modifier.padding(top = Spacing.xl, bottom = Spacing.s), color = c.ornamentText)
        val period: (Period) -> Unit = { state.goal = state.goal.copy(period = it) }
        Box(Modifier.fillMaxWidth().heightIn(min = 52.dp), contentAlignment = Alignment.CenterStart) {
            if (prototype) TrialTabs(goal.period, period, custom)
            else UnderlineTabs(Period.entries.map { it.name }, goal.period.ordinal, { period(Period.entries[it]) })
        }
        Spacer(Modifier.height(Spacing.l))
        val toggle = Modifier.testTag("$side-switch")
        val changeReminder: (Boolean) -> Unit = { state.goal = state.goal.copy(reminder = it) }
        if (prototype) TrialSwitch(message, goal.reminder, changeReminder, toggle)
        else SwitchRow(message, goal.reminder, changeReminder, toggle)
        Spacer(Modifier.height(Spacing.l))
        val button = Modifier.fillMaxWidth().testTag("$side-save")
        val save = { state.saved = state.goal }
        if (prototype) TrialButton(action, icon, !saved, save, button)
        else PrimaryButton(action, save, button, enabled = !saved, icon = icon)
    }
}
