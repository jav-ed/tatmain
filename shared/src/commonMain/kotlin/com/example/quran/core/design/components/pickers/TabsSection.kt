package com.example.quran.core.design.components.pickers

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.theme.QuranTheme

/**
 * A titled choice of two to five short names ("From", "Clock", "Reminder before the prayer"): the small gold label every group of choices has (see [com.example.quran.core.design.components.pages.PageSection]) and the names under it as
 * underline tabs, in one line with the chosen one underlined. No gap is put between the label and the tabs: the label and its names are one group, and a tab already has room above its letters.
 * [selected] is the index of the chosen name, or null while none is chosen.
 */
@Composable
fun TabsSection(title: String, labels: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
        UnderlineTabs(labels, selected, onSelect)
    }
}
