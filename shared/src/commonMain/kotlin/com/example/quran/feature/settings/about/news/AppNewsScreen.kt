package com.example.quran.feature.settings.about.news

import androidx.compose.runtime.Composable
import com.example.quran.core.release.RELEASE_PAGE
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

const val APP_NEWS_TITLE = "Tatmain is young"

/** Only the feedback draft offers the build and Android version. The reader sees both before opening it. */
@Composable
fun AppNewsScreen(version: String?, onBack: () -> Unit) {
    val mail = rememberMailOpener()
    val type = QuranTheme.typography
    PageScaffold(title = APP_NEWS_TITLE, onBack = onBack) {
        NoWidowText("How has Tatmain been for you?", type.entry)
        NoWidowText("If something got in your way, please tell us where it happened and what you expected.", type.body)
        if (version != null) {
            NoWidowText("The draft includes $version. You can change it before you send it.", type.caption, color = QuranTheme.colors.textSecondary)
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
