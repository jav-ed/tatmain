package com.example.quran.core.design.components.pickers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.selection.ChoiceStrip
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** Short settings have a fixed selection. Longer lists and optional choices keep the scrollable strip. */
@Composable
fun TabsSection(title: String, labels: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
        if (labels.size in 2..3 && selected != null) {
            SegmentedTabs(labels, selected, onSelect, Modifier.padding(top = Spacing.s))
        } else if (labels.size in 4..6 && selected != null) {
            ChoiceStrip(labels, selected, onSelect)
        } else {
            UnderlineTabs(labels, selected, onSelect)
        }
    }
}
