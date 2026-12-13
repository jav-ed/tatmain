package com.example.quran.catalogue

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.components.cards.PageCard
import com.example.quran.core.design.components.controls.*
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.fields.ValueField
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.SettingRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme

@Composable
internal fun Controls(names: Boolean) {
    var minutes by remember { mutableIntStateOf(15) }
    var enabled by remember { mutableStateOf(true) }
    var saved by remember { mutableStateOf<Int?>(null) }
    val type = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText("Reading goal", type.entry)
        ComponentName(names, "ChoiceChip")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            // Mirror the row, while keeping the English number and unit together inside each chip.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                listOf(5, 15, 30, 60).forEach { value ->
                    ChoiceChip("$value min", minutes == value, { minutes = value })
                }
            }
        }
        ComponentName(names, "SeekBar")
        SeekBar(minutes, 1, 60, { minutes = it }, "Minutes", ::duration, Modifier.fillMaxWidth())
        ComponentName(names, "Stepper")
        Stepper(duration(minutes), { minutes = maxOf(1, minutes - 1) }, { minutes = minOf(60, minutes + 1) },
            decreaseLabel = "One minute less", increaseLabel = "One minute more", atStart = true)
        ComponentName(names, "SwitchRow")
        SwitchRow("Daily reminder", enabled, {
            enabled = it
            if (!it) saved = null
        })
        ComponentName(names, "PrimaryButton")
        PrimaryButton("Save reminder", { saved = minutes }, Modifier.fillMaxWidth(), enabled = enabled && saved != minutes)
        saved?.let { QuranText("Saved for ${duration(it)}", type.body) }
        ComponentName(names, "TextButton")
        TextButton("Reset", {
            minutes = 15
            enabled = true
            saved = null
        }, atStart = true)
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
        SearchField(query, { query = it }, "Find a palette", { focus.clearFocus() })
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
internal fun Surfaces(names: Boolean, open: () -> Unit) {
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
        listOf("Morning", "Evening").forEach { time ->
            ChoiceRow(time, selection == time, { selection = time })
        }
    }
    PageSection("Rows and sheets") {
        ComponentName(names, "SettingRow · SheetHost · SheetSurface · SheetFoot")
        SettingRow("Preview settings", open, value = "Theme and text")
        HairlineDivider()
        ComponentName(names, "MenuRow")
        MenuRow("Appearance", "Change the palette and motion", open, icon = LucideIcons.Settings)
    }
}

@Composable
private fun ComponentName(visible: Boolean, name: String) {
    if (visible) QuranText(name, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
}
