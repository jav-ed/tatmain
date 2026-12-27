package com.example.quran.feature.settings.about.contact

import androidx.compose.runtime.Composable
import com.example.quran.core.contact.AddressCopy
import com.example.quran.core.contact.NoMailNotice
import com.example.quran.core.contact.rememberMailOpener
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutContactText

/**
 * How to reach us (owner, 2026-10-30; Project_Manag/Docs/Contact/contact_Plan.md): three reasons, each opening the reader's own email app with a draft, then the address to copy for anyone who
 * writes from somewhere else. The app sends nothing: the letter goes from the reader's email app, and only when the reader presses send (the Privacy page says so). Where no email app opens, the
 * page says that in words and the address below is the answer. A reader who comes from a check of the text that failed has what it [found] written into the letter, and the page says so.
 */
@Composable
fun ContactScreen(onBack: () -> Unit, found: String? = null) {
    val typography = QuranTheme.typography
    val opener = rememberMailOpener()
    PageScaffold(title = SettingsAboutContactText.title, onBack = onBack) {
        NoWidowText(SettingsAboutContactText.lead, typography.entry)
        NoWidowText(
            SettingsAboutContactText.leadMore,
            typography.body, color = QuranTheme.colors.textSecondary,
        )
        if (found != null) NoWidowText(SettingsAboutContactText.foundInLetter, typography.body)
        RowGroup(SettingsAboutContactText.whatAbout) {
            ContactReason.entries.forEach { reason ->
                row { MenuRow(reason.title, reason.summary, { opener.open(contactDraft(reason, found)) }, icon = reason.icon) }
            }
        }
        if (opener.failed) NoMailNotice()
        PageSection(SettingsAboutContactText.writeYourself) {
            NoWidowText(SettingsAboutContactText.writeFrom, typography.body)
            AddressCopy()
            NoWidowText(SettingsAboutContactText.sendsNothing, typography.caption, color = QuranTheme.colors.textSecondary)
        }
    }
}
