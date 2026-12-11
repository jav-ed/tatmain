package com.example.quran.feature.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * What the page of all features is about: the Quran's block and under it every feature as one calm line, in [sections]. The page ([MainMenuScreen]) and the view that brings the same
 * features over the home are both drawn with this, so the two never disagree about which features there are or how a line looks.
 */
@Composable
fun MenuBody(reading: ReadingPlace, quranLine: String, onOpenQuran: () -> Unit, sections: List<MenuSection>, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(modifier.fillMaxWidth()) {
        ReadingBlock(reading, quranLine, onOpenQuran)
        sections.forEach { section ->
            // The name of a section, in the label style and the ornament color like the groups of the settings page.
            QuranText(section.title, typography.label, color = colors.ornamentText, modifier = Modifier.padding(top = Spacing.xl + Spacing.xs, bottom = Spacing.xs).semantics { heading() })
            section.lines.forEachIndexed { index, line ->
                if (index > 0) HairlineDivider()
                MenuLineRow(line)
            }
        }
    }
}
