package com.example.quran.catalogue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.components.controls.buttons.PillButton
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.design.typography.typography

private enum class Section { Controls, Fields, Surfaces, Colors, Type, Spacing }

/** The desktop window and the offscreen driver draw the same controls. All edits live for this preview only. */
@Composable
fun ComponentCatalogue(settings: ReadingSettings = ReadingSettings(), systemDark: Boolean = false, reduceMotion: Boolean = false) {
    var theme by remember { mutableStateOf(settings.themeFor(systemDark)) }
    var section by remember { mutableStateOf(Section.Controls) }
    var options by remember { mutableStateOf(false) }
    var names by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    var rtl by remember { mutableStateOf(direction == LayoutDirection.Rtl) }
    var large by remember { mutableStateOf(false) }
    var still by remember { mutableStateOf(reduceMotion) }
    val typography = settings.typography()
    QuranTheme(theme, typography) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides if (large) Density(density.density, LARGE_SCALE) else density,
            LocalSystemReducesMotion provides still,
        ) {
            Box(Modifier.fillMaxSize().background(QuranTheme.colors.background), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize().padding(horizontal = Spacing.pageSide)) {
                    Header(theme) { options = true }
                    SectionTabs(section) { section = it }
                    // Switching sections starts a fresh example. Changing the palette preserves its exact state.
                    key(section) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = Spacing.xl),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
                        ) {
                            when (section) {
                                Section.Controls -> Controls(names)
                                Section.Fields -> Fields(names)
                                Section.Surfaces -> Surfaces(names, theme.displayName, open = { options = true }, colors = { section = Section.Colors })
                                Section.Colors -> Colors(theme.palette)
                                Section.Type -> TypeSamples()
                                Section.Spacing -> SpacingSamples()
                            }
                        }
                    }
                }
                SheetHost(options, onDismiss = { options = false }) {
                    SheetSurface(foot = FootAction.Ready("Done", { options = false })) {
                        QuranText("Preview", typography.title)
                        SwitchRow("Show component names", names, { names = it })
                        if (density.fontScale < LARGE_SCALE) SwitchRow("Large text", large, { large = it })
                        SwitchRow("Right to left", rtl, { rtl = it })
                        SwitchRow("Reduce motion", still, { still = it })
                        QuranText("Palette", typography.entry)
                        AppTheme.entries.forEach { palette ->
                            ChoiceRow(palette.displayName, palette == theme, { theme = palette })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTabs(section: Section, choose: (Section) -> Unit) {
    // At larger text sizes, keep the three component groups and the three style references in sight.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perRow = if (maxWidth < SINGLE_ROW_WIDTH * LocalDensity.current.fontScale) 3 else Section.entries.size
        Column {
            Section.entries.chunked(perRow).forEach { group ->
                UnderlineTabs(
                    labels = group.map { it.name },
                    selected = group.indexOf(section).takeIf { it >= 0 },
                    onSelect = { choose(group[it]) },
                )
            }
        }
    }
}

@Composable
private fun Header(theme: AppTheme, open: () -> Unit) {
    val type = QuranTheme.typography
    FlowRow(
        Modifier.fillMaxWidth().padding(top = Spacing.l, bottom = Spacing.s),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        QuranText("Components", type.title, Modifier.align(Alignment.CenterVertically).padding(end = Spacing.s))
        PillButton(open, onClickLabel = "Preview settings") {
            LucideIcon(LucideIcons.SlidersHorizontal, QuranTheme.colors.text, size = Spacing.l)
            QuranText(theme.displayName, type.label)
        }
    }
}

private val SINGLE_ROW_WIDTH = Spacing.narrowScreenBelow - Spacing.pageSide * 2
private const val LARGE_SCALE = 1.5f
