package com.example.quran.core.contact

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.rememberCopyFeedback
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutContactText
import com.example.quran.core.language.words.SharedActionsText

/**
 * The address as text with the button that copies it: the way to write when no email app opens, and the plain way for anyone who prefers to write from somewhere else. Nothing is copied
 * until the reader presses the button, and the word on it says "Copied" for a moment.
 */
@Composable
internal fun AddressCopy(modifier: Modifier = Modifier, inline: Boolean = false) {
    // The one plain-text clipboard call that every target has in common code, as in the reader and the backup page.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by rememberCopyFeedback()
    val copy = {
        clipboard.setText(AnnotatedString(SupportContact.EMAIL))
        copied = true
    }
    // The soft break is for display only. Copy and screen readers use the original address.
    val address = SupportContact.EMAIL.replace("@", "@\u200B")
    val spoken = Modifier.semantics { contentDescription = SupportContact.EMAIL }
    if (inline) {
        Row(modifier.clickable(role = Role.Button, onClickLabel = SettingsAboutContactText.copyAddress, onClick = copy)
            .heightIn(min = Spacing.touchTarget), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(address, QuranTheme.typography.body, spoken.weight(1f), color = QuranTheme.colors.ornamentText)
            LucideIcon(if (copied) LucideIcons.Check else LucideIcons.Copy, QuranTheme.colors.accent, size = IconSize.small)
            QuranText(if (copied) SharedActionsText.copied else SharedActionsText.copy, QuranTheme.typography.label)
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(address, QuranTheme.typography.entry, spoken)
            TextButton(if (copied) SharedActionsText.copied else SettingsAboutContactText.copyAddress, copy, atStart = true)
        }
    }
}

/**
 * Said in words when the reader's phone opened no email app: what happened and what to do instead. The address to copy is in the part right under it on the same page.
 */
@Composable
internal fun NoMailNotice(modifier: Modifier = Modifier) {
    NoticeCard(
        LucideIcons.Mail,
        SettingsAboutContactText.noMail,
        SettingsAboutContactText.noMailLine,
        modifier,
    )
}
