package com.example.quran.feature.settings.about.contact

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.delay

/**
 * The address as text with the button that copies it: the way to write when no email app opens, and the plain way for anyone who prefers to write from somewhere else. Nothing is copied
 * until the reader presses the button, and the word on it says "Copied" for a moment.
 */
@Composable
internal fun AddressCopy(modifier: Modifier = Modifier) {
    // The one plain-text clipboard call that every target has in common code, as in the reader and the backup page.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (!copied) return@LaunchedEffect
        delay(COPIED_SHOWN_MILLIS)
        copied = false
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // At a large text size a line may break after the @ and never inside a name. The zero-width space is only in what is drawn: the screen reader and the Copy button have the plain address.
        QuranText(SupportContact.EMAIL.replace("@", "@\u200B"), QuranTheme.typography.entry, Modifier.semantics { contentDescription = SupportContact.EMAIL })
        TextButton(if (copied) "Copied" else "Copy the address", { clipboard.setText(AnnotatedString(SupportContact.EMAIL)); copied = true }, atStart = true)
    }
}

/**
 * Said in words when the reader's phone opened no email app: what happened and what to do instead. The address to copy is in the part right under it on the same page.
 */
@Composable
internal fun NoMailNotice(modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(Spacing.l)).background(colors.surface).padding(Spacing.l).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        LucideIcon(LucideIcons.Mail, colors.textSecondary, size = 24.dp)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText("No email app opened", typography.body.copy(fontWeight = FontWeight.SemiBold))
            NoWidowText("Copy the address below and write from the app you use for email.", typography.caption, color = colors.textSecondary)
        }
    }
}

// How long the button says "Copied", as long as on the backup page, whose button is a word in a row of words too.
private const val COPIED_SHOWN_MILLIS = 1500L
