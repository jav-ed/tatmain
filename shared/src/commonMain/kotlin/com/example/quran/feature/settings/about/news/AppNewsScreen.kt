package com.example.quran.feature.settings.about.news

import com.example.quran.core.language.words.SettingsAboutContactText
import com.example.quran.core.language.words.SettingsAboutNewsText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.SectionRule
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.release.ISSUES_PAGE
import com.example.quran.core.release.RELEASE_PAGE
import com.example.quran.core.release.REPORT_BUG
import com.example.quran.core.release.SUGGEST_CHANGE
import com.example.quran.core.contact.AddressCopy
import com.example.quran.core.contact.NoMailNotice
import com.example.quran.core.contact.rememberMailOpener
import com.example.quran.feature.settings.about.credits.source.LinkText
import kotlinx.coroutines.launch

internal val BUG_LABEL: String get() = SettingsAboutNewsText.reportBugGitHub
internal val PUBLIC_REPORTS: String get() = SettingsAboutNewsText.gitHubPublic

@Composable
fun AppNewsScreen(version: String?, onBack: () -> Unit) {
    val mail = rememberMailOpener()
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    PageScaffold(title = SharedPagesText.feedback, onBack = onBack, panelScroll = scroll) {
        Column {
            FeedbackLetter()
            QuranText(SettingsAboutContactText.writeToUs, type.title, Modifier.padding(vertical = Spacing.xs).semantics { heading() })
            NoWidowText(SettingsAboutNewsText.chooseTopic, type.body, color = colors.textSecondary)
            if (mail.failed) NoMailNotice()
            AddressCopy(Modifier.fillMaxWidth(), inline = true)
        }
        Column {
            SectionRule(SettingsAboutNewsText.emailTeam)
            FeedbackTopic.entries.forEachIndexed { index, topic ->
                if (index > 0) HairlineDivider(Modifier.padding(start = Spacing.xxl))
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            mail.open(topic.draft(version))
                            // At larger text sizes the address and the failure notice may be above the viewport.
                            if (mail.failed) scope.launch { scroll.scrollTo(0) }
                        }
                        .heightIn(min = Spacing.touchTarget).padding(vertical = Spacing.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    LucideIcon(topic.icon, colors.accent, size = IconSize.regular)
                    QuranText(topic.label, type.body, Modifier.weight(1f))
                    LucideIcon(LucideIcons.ArrowUpRight, colors.textSecondary, size = IconSize.small)
                }
            }
            if (version != null) {
                NoWidowText(SettingsAboutNewsText.draftIncludes(version), type.caption, color = colors.textSecondary)
            }
        }
        Column {
            SectionRule(SettingsAboutNewsText.onGitHub)
            NoWidowText(PUBLIC_REPORTS, type.caption, Modifier.padding(top = Spacing.s), color = colors.textSecondary)
            PublicLinks(REPORT_BUG, SettingsAboutNewsText.reportBug, SUGGEST_CHANGE, SettingsAboutNewsText.suggestIdea)
            HairlineDivider()
            PublicLinks(ISSUES_PAGE, SettingsAboutNewsText.knownIssues, RELEASE_PAGE, SettingsAboutNewsText.releases)
        }
    }
}

@Composable
private fun PublicLinks(first: String, firstLabel: String, second: String, secondLabel: String) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        LinkText(first, Modifier.padding(end = Spacing.m), firstLabel)
        LinkText(second, label = secondLabel)
    }
}
