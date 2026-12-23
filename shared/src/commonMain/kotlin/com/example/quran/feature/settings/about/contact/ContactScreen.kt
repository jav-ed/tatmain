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

/**
 * How to reach us (owner, 2026-10-30; Project_Manag/Docs/Contact/contact_Plan.md): three reasons, each opening the reader's own email app with a draft, then the address to copy for anyone who
 * writes from somewhere else. The app sends nothing: the letter goes from the reader's email app, and only when the reader presses send (the Privacy page says so). Where no email app opens, the
 * page says that in words and the address below is the answer. A reader who comes from a check of the text that failed has what it [found] written into the letter, and the page says so.
 */
@Composable
fun ContactScreen(onBack: () -> Unit, found: String? = null) {
    val typography = QuranTheme.typography
    val opener = rememberMailOpener()
    PageScaffold(title = "Contact us", onBack = onBack) {
        NoWidowText("You can write to us about anything.", typography.entry)
        NoWidowText(
            "A question, a mistake, a thought, or something in the app that you would like us to look at. We will inshallah answer.",
            typography.body, color = QuranTheme.colors.textSecondary,
        )
        if (found != null) NoWidowText("What the check found is written into your letter.", typography.body)
        RowGroup("What is it about?") {
            ContactReason.entries.forEach { reason ->
                row { MenuRow(reason.title, reason.summary, { opener.open(contactDraft(reason, found)) }, icon = reason.icon) }
            }
        }
        if (opener.failed) NoMailNotice()
        PageSection("Or write yourself") {
            NoWidowText("Write from your own email app to", typography.body)
            AddressCopy()
            NoWidowText("This app sends nothing. Your email app sends the letter, and only when you press send.", typography.caption, color = QuranTheme.colors.textSecondary)
        }
    }
}
