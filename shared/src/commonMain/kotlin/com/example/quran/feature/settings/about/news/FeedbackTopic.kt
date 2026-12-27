package com.example.quran.feature.settings.about.news

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.SettingsAboutNewsText
import com.example.quran.core.language.words.SettingsAboutReportText
import com.example.quran.feature.settings.about.contact.ContactReason
import com.example.quran.feature.settings.about.contact.contactDraft

internal enum class FeedbackTopic(private val labelWords: () -> String, val icon: ImageVector) {
    Problem({ SettingsAboutNewsText.problem }, LucideIcons.Bug),
    Idea({ SettingsAboutNewsText.improvement }, LucideIcons.Lightbulb),
    Credit({ SettingsAboutNewsText.creditsTopic }, LucideIcons.HandHeart),
    Source({ SettingsAboutNewsText.sourcesTopic }, LucideIcons.Library),
    Other({ SettingsAboutReportText.other }, LucideIcons.MessageCircle);

    val label: String get() = labelWords()

    fun draft(version: String?): MailDraft {
        val body = when (this) {
            Problem -> SettingsAboutNewsText.problemDraft
            Idea -> SettingsAboutNewsText.ideaDraft
            Credit -> contactDraft(ContactReason.Source).body
            Source -> SettingsAboutNewsText.sourceDraft
            Other -> contactDraft(ContactReason.Ask).body
        }
        val subject = if (version == null) "Tatmain · $label" else "$label · $version"
        return MailDraft(SupportContact.EMAIL, subject, body)
    }
}
