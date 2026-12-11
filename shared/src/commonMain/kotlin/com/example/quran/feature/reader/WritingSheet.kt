package com.example.quran.feature.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.FootAction
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme

/**
 * The sheet over the reader in which the reader writes something (the notes on an ayah, the name of a collection): a [SheetSurface] that rises above the keyboard, so the field being written in stays in view,
 * with the [title] and the [place] it is for under it, the close symbol, and then what the sheet holds. The other sheets of the reader are a [SheetSurface] of their own, without a field.
 */
@Composable
internal fun WritingSheet(title: String, place: String, onClose: () -> Unit, modifier: Modifier = Modifier, foot: FootAction? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    SheetSurface(modifier, avoidKeyboard = true, foot = foot) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                QuranText(title, typography.title.copy(textDirection = TextDirection.ContentOrLtr), Modifier.semantics { heading() })
                // The place holds a surah name, which never breaks after its hyphen.
                NameText(place, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, "Close", onClose)
        }
        content()
    }
}
