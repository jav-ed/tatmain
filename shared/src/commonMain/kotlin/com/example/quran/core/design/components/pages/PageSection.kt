package com.example.quran.core.design.components.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * A part of a page: a hairline, a heading in the label style and the ornament color (a heading for a screen reader too), and what belongs to it. The pages of the app set
 * their section labels the same way (the credits, the prayer settings), so the heading is never an eyebrow above a bigger heading but the name of the part itself.
 */
@Composable
fun PageSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        PageSectionHead(title)
        content()
    }
}

/**
 * The head of a [PageSection] on its own: the hairline and the heading with the room between them. For a lazy list, whose rows are items of their own and cannot sit inside one
 * [PageSection]. The page puts [Spacing.s] under it, as [PageSection] does.
 */
@Composable
fun PageSectionHead(title: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        HairlineDivider()
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
    }
}
