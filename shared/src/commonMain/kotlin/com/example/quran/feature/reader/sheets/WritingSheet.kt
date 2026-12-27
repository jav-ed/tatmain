package com.example.quran.feature.reader.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPagesText

/**
 * The sheet over the reader in which the reader writes something (the notes on an ayah, the name of a collection): a [SheetSurface] that rises above the keyboard, so the field being written in stays in view,
 * with the [title] and the [place] it is for under it, the close symbol, and then what the sheet holds. The other sheets of the reader are a [SheetSurface] of their own, without a field.
 */
@Composable
internal fun WritingSheet(title: String, place: String, onClose: () -> Unit, modifier: Modifier = Modifier, foot: FootAction? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    SheetSurface(
        modifier.semantics { paneTitle = title },
        avoidKeyboard = true, foot = foot, verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(end = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(title, typography.title.copy(textDirection = TextDirection.ContentOrLtr), Modifier.semantics { heading() })
                // The place holds a surah name, which never breaks after its hyphen.
                NameText(place, typography.label.copy(textDirection = TextDirection.ContentOrLtr), color = colors.ornamentText)
            }
            IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose, Modifier.size(Spacing.touchTarget))
        }
        content()
    }
}
