package com.example.quran.core.design.components.rows

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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

/** What a [RowGroup] collects: its rows in order, each drawn by its own lambda, so a row that is not offered on a platform is simply not added. */
class RowGroupScope {
    internal val rows = mutableListOf<@Composable () -> Unit>()

    fun row(content: @Composable () -> Unit) {
        rows += content
    }
}

/**
 * A named group of rows on a menu or a settings page: the name in the label style and the ornament color (a heading for a screen reader too), then the rows with a hairline
 * between them. There is no hairline after the last row, the space around the group says where it ends, so a page of several groups reads as parts and not as one long list.
 * The name is the name of the group itself, never a label above a bigger heading. [title] is null for a group that needs none.
 */
@Composable
fun RowGroup(title: String?, modifier: Modifier = Modifier, content: RowGroupScope.() -> Unit) {
    val rows = RowGroupScope().apply(content).rows
    Column(modifier.fillMaxWidth()) {
        // A group that is a single way out of the page (the row that opens the long page of everything) needs no name, the space above it is enough.
        if (title != null) {
            QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.padding(top = Spacing.m, bottom = Spacing.xs).semantics { heading() })
        } else {
            Spacer(Modifier.height(Spacing.m))
        }
        rows.forEachIndexed { index, row ->
            if (index > 0) HairlineDivider()
            row()
        }
    }
}
