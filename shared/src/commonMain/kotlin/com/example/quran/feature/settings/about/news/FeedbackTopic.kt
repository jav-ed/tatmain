package com.example.quran.feature.settings.about.news

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.feature.settings.about.contact.ContactReason
import com.example.quran.feature.settings.about.contact.contactDraft

internal enum class FeedbackTopic(val label: String, val icon: ImageVector) {
    Problem("Report a problem", LucideIcons.Bug),
    Idea("Suggest an improvement", LucideIcons.Lightbulb),
    Credit("Credits and removal requests", LucideIcons.HandHeart),
    Source("Questions about sources", LucideIcons.Library),
    Other("Something else", LucideIcons.MessageCircle);

    fun draft(version: String?): MailDraft {
        val body = when (this) {
            Problem -> "Hello,\n\nWhat I was trying to do\n\nWhat happened\n\nWhat I expected"
            Idea -> "Hello,\n\nMy suggestion for Tatmain\n\nHow it would help me"
            Credit -> contactDraft(ContactReason.Source).body
            Source -> "Hello,\n\nI have a question about a source in Tatmain.\n\nWhere I saw it\n\nMy question"
            Other -> contactDraft(ContactReason.Ask).body
        }
        val subject = if (version == null) "Tatmain · $label" else "$label · $version"
        return MailDraft(SupportContact.EMAIL, subject, body)
    }
}
