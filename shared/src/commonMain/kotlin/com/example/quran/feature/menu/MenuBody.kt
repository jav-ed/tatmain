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

/** A single reading panel followed by the same ordered sections at every width. */
@Composable
internal fun MenuBody(
    reading: ReadingPlace,
    onOpenQuran: () -> Unit,
    sections: List<MenuSection>,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val inset = Modifier.padding(horizontal = Spacing.pageSide)
    Column(modifier.fillMaxWidth()) {
        ReadingBlock(reading, onOpenQuran, inset)
        sections.forEach { section ->
            QuranText(
                section.title, typography.label, color = colors.ornamentText,
                modifier = inset.padding(top = Spacing.xl, bottom = Spacing.xs).semantics { heading() },
            )
            section.lines.forEachIndexed { index, line ->
                if (index > 0) HairlineDivider(inset)
                MenuLineRow(line)
            }
        }
    }
}
