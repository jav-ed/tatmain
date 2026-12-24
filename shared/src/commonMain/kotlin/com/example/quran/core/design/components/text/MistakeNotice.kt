package com.example.quran.core.design.components.text

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.translations.mistakes.MistakeHere
import com.example.quran.core.translations.mistakes.lineAt

/** The way on beside a notice: its [words] there and what they [open]. "Why?", or "Get the corrected text" once there is one. */
class NoticeLink(val words: (MistakeHere) -> String, val open: (MistakeHere) -> Unit)

/**
 * One line above the words of a translation that is known to be wrong here (owner, 2026-12-24). Above and not below, so it is read before the words. It stays a line and never a card: in some
 * translations many ayat of a page have one. [link] is the way on beside it; without one the line says the same and leads nowhere, for a view that is listened to.
 */
@Composable
fun MistakeNotice(here: MistakeHere, link: NoticeLink?, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    Row(
        modifier.then(if (link == null) Modifier else Modifier.clickable(role = Role.Button) { link.open(here) }).padding(vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.Top,
    ) {
        // The sign grows with the text and stands at its first line, also when large text needs a second one.
        val (size, line) = with(LocalDensity.current) { ICON.toDp() to QuranTheme.typography.label.lineHeight.toDp() }
        LucideIcon(LucideIcons.CircleAlert, colors.ornamentText, Modifier.padding(top = ((line - size) / 2).coerceAtLeast(0.dp)), size = size)
        val words = buildAnnotatedString {
            append(here.mistake.lineAt(here.ref))
            if (link != null) withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold)) { append(" ${link.words(here)}") }
        }
        QuranText(words, QuranTheme.typography.label, color = colors.ornamentText)
    }
}

private val ICON = 16.sp
