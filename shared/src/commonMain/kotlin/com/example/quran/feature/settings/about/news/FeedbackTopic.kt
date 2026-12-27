package com.example.quran.feature.settings.about.news

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.SettingsNewsText
import com.example.quran.core.language.words.SettingsReportText
import com.example.quran.feature.settings.about.contact.ContactReason
import com.example.quran.feature.settings.about.contact.contactDraft

internal enum class FeedbackTopic(private val labelWords: () -> String, val icon: ImageVector) {
    Problem({ SettingsNewsText.problem }, LucideIcons.Bug),
    Idea({ SettingsNewsText.improvement }, LucideIcons.Lightbulb),
    Credit({ SettingsNewsText.creditsTopic }, LucideIcons.HandHeart),
    Source({ SettingsNewsText.sourcesTopic }, LucideIcons.Library),
    Other({ SettingsReportText.other }, LucideIcons.MessageCircle);

    val label: String get() = labelWords()

    fun draft(version: String?): MailDraft {
        val body = when (this) {
            Problem -> SettingsNewsText.problemDraft
            Idea -> SettingsNewsText.ideaDraft
            Credit -> contactDraft(ContactReason.Source).body
            Source -> SettingsNewsText.sourceDraft
            Other -> contactDraft(ContactReason.Ask).body
        }
        val subject = if (version == null) "Tatmain · $label" else "$label · $version"
        return MailDraft(SupportContact.EMAIL, subject, body)
    }
}
