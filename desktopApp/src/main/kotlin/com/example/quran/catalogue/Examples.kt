package com.example.quran.catalogue

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.components.cards.PageCard
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.StepArrow
import com.example.quran.core.design.components.controls.StepperRow
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.controls.seek.bar.ValueRuler
import com.example.quran.core.design.components.controls.selection.ActionChip
import com.example.quran.core.design.components.controls.selection.ActionChips
import com.example.quran.core.design.components.controls.selection.ChoiceChip
import com.example.quran.core.design.components.controls.selection.ChoiceChips
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SettingRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.feature.settings.reading.controls.typography.LineSpacingPicker

@Composable
internal fun Controls(names: Boolean) {
    var minutes by remember { mutableIntStateOf(15) }
    var enabled by remember { mutableStateOf(true) }
    var saved by remember { mutableStateOf<Int?>(null) }
    val type = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText("Reading goal", type.entry)
        ComponentName(names, "ChoiceChip")
        ChoiceChips {
            listOf(5, 15, 30, 60).forEach { value ->
                ChoiceChip("$value min", minutes == value, { minutes = value })
            }
        }
        ComponentName(names, "SeekBar")
        SeekBar({ minutes }, 1, 60, { minutes = it }, "Minutes", ::duration, Modifier.fillMaxWidth())
        ComponentName(names, "StepperRow · Stepper")
        StepperRow(
            "Minutes per day", minutes.toString(), 40.dp,
            onDecrease = { minutes = maxOf(1, minutes - 1) }, onIncrease = { minutes = minOf(60, minutes + 1) },
            canDecrease = minutes > 1, canIncrease = minutes < 60,
            decreaseLabel = "One minute less", increaseLabel = "One minute more",
        )
        ComponentName(names, "SwitchRow")
        SwitchRow("Daily reminder", enabled, {
            enabled = it
            if (!it) saved = null
        })
        ComponentName(names, "PrimaryButton")
        PrimaryButton("Save reminder", { saved = minutes }, Modifier.fillMaxWidth(), enabled = enabled && saved != minutes)
        if (saved == minutes) QuranText("Saved for ${duration(minutes)}", type.body)
        ComponentName(names, "TextButton")
        TextButton("Reset", {
            minutes = 15
            enabled = true
            saved = null
        }, atStart = true)
    }
    PageSection("Text controls") {
        var size by remember { mutableIntStateOf(18) }
        var spacing by remember { mutableStateOf(LineSpacing.Normal) }
        var selected by remember { mutableIntStateOf(0) }
        ComponentName(names, "SegmentedTabs")
        SegmentedTabs(listOf("Ruler", "Line spacing"), selected, { selected = it })
        if (selected == 0) {
            ComponentName(names, "ValueRuler")
            QuranText(size.toString(), type.figure)
            ValueRuler(size, 13..28, "Text size", size.toString(), { size = it })
        } else {
            ComponentName(names, "LineSpacingPicker")
            LineSpacingPicker(spacing) { spacing = it }
        }
    }
    PageSection("Step arrows") {
        var page by remember { mutableIntStateOf(1) }
        ComponentName(names, "StepArrow")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            StepArrow(LucideIcons.ChevronLeft, "Previous page", page > 1, { page-- })
            QuranText("$page / 3", type.figure.copy(textDirection = TextDirection.Ltr))
            StepArrow(LucideIcons.ChevronRight, "Next page", page < 3, { page++ })
        }
    }
}

private fun duration(minutes: Int) = if (minutes == 1) "1 minute" else "$minutes minutes"

@Composable
internal fun Fields(names: Boolean) {
    val focus = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf(TextFieldValue()) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        ComponentName(names, "SearchField")
        SearchField(query, { query = it }, "Find a palette")
        if (query.isEmpty()) {
            ComponentName(names, "ActionChip")
            ActionChips {
                for (palette in AppTheme.entries.take(3)) {
                    ActionChip(palette.displayName, { query = palette.displayName })
                }
            }
        }
        if (query.isNotBlank()) {
            val matches = AppTheme.entries.filter { it.displayName.contains(query.trim(), ignoreCase = true) }
            QuranText(if (matches.isEmpty()) "No matching palettes" else matches.joinToString { it.displayName }, QuranTheme.typography.body)
        }
    }
    PageSection("Collection") {
        val problem = if (name.isNotEmpty() && name.count { it.isLetter() } < 2) "Enter at least two letters" else null
        ComponentName(names, "ValueField")
        ValueField("Name", name, { name = it }, hint = "Morning reading", problem = problem)
        ComponentName(names, "WritingField")
        WritingField(note, { note = it }, "Add a note", maxLines = 4)
        TextButton("Clear fields", {
            query = ""
            name = ""
            note = TextFieldValue()
            focus.clearFocus()
        }, atStart = true)
    }
}

@Composable
internal fun Surfaces(names: Boolean, palette: String, open: () -> Unit, colors: () -> Unit) {
    var selection by remember { mutableStateOf("Morning") }
    val type = QuranTheme.typography
    ComponentName(names, "PageCard")
    PageCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText("$selection reading", type.title)
            QuranText("15 minutes a day", type.body.copy(textDirection = TextDirection.Ltr), color = QuranTheme.colors.textSecondary)
        }
    }
    PageSection("Time of day") {
        ComponentName(names, "ChoiceRow")
        ChoiceRows(listOf("Morning", "Evening")) { time ->
            ChoiceRow(time, selection == time, { selection = time })
        }
    }
    PageSection("Notice") {
        ComponentName(names, "NoticeCard")
        NoticeCard(LucideIcons.WifiOff, "Offline", "You can still use the items saved on this device.")
    }
    PageSection("Rows and sheets") {
        ComponentName(names, "SettingRow · SheetHost · SheetSurface · SheetFoot")
        SettingRow("Preview settings", open, value = palette)
        HairlineDivider()
        ComponentName(names, "MenuRow")
        MenuRow("Color roles", "See values and contrast for $palette", colors, icon = LucideIcons.SlidersHorizontal)
    }
}

@Composable
private fun ComponentName(visible: Boolean, name: String) {
    if (visible) QuranText(name, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
}
