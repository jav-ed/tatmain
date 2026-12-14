package com.example.quran.feature.settings.about.news

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.release.RELEASE_PAGE
import com.example.quran.core.release.ISSUES_PAGE
import com.example.quran.core.release.REPORT_BUG
import com.example.quran.core.release.SUGGEST_CHANGE
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.settings.about.contact.AddressCopy
import com.example.quran.feature.settings.about.contact.NoMailNotice
import com.example.quran.feature.settings.about.contact.rememberMailOpener
import com.example.quran.feature.settings.about.credits.source.LinkText

const val APP_NEWS_TITLE = "Feedback"
internal const val BUG_LABEL = "Report a bug on GitHub"
internal const val PUBLIC_REPORTS = "GitHub posts are public. Please leave out personal details."

/** Only the feedback draft offers the build and Android version. The reader sees both before opening it. */
@Composable
fun AppNewsScreen(version: String?, onBack: () -> Unit) {
    val mail = rememberMailOpener()
    val type = QuranTheme.typography
    PageScaffold(title = APP_NEWS_TITLE, onBack = onBack) {
        NoWidowText("What could we improve?", type.entry)
        NoWidowText("If something broke or a screen was hard to use, tell us where it happened and what you expected.", type.body)
        NoWidowText(PUBLIC_REPORTS, type.caption, color = QuranTheme.colors.textSecondary)
        Column {
            LinkText(REPORT_BUG, label = BUG_LABEL)
            LinkText(SUGGEST_CHANGE, label = "Suggest an improvement on GitHub")
            LinkText(ISSUES_PAGE, label = "View known issues")
        }
        NoWidowText("Prefer to write privately?", type.entry)
        if (version != null) {
            NoWidowText("The email draft includes $version. You can change it before you send it.", type.caption, color = QuranTheme.colors.textSecondary)
        }
        RowGroup(null) {
            row {
                MenuRow("Write to us", "Open a draft in your email app", {
                    val subject = if (version == null) "Tatmain feedback" else "Feedback · $version"
                    mail.open(MailDraft(SupportContact.EMAIL, subject, "Hello,\n\nHere is what I noticed while using Tatmain."))
                }, icon = LucideIcons.Mail)
            }
        }
        if (mail.failed) NoMailNotice()
        AddressCopy()
        LinkText(RELEASE_PAGE, label = "Releases on GitHub")
    }
}
