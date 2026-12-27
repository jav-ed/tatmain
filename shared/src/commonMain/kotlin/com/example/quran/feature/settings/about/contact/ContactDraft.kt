package com.example.quran.feature.settings.about.contact

import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.language.words.SettingsAboutContactText

/**
 * The letter the reader's email app opens: the subject starts with the app's name so the owner knows at a glance where it came from, the body is in the reader's voice with a neutral greeting
 * (the reader may or may not be a Muslim, and these words are theirs), then the lines to fill in. It holds nothing about the reader or the phone, and nothing about any one item: the reader says
 * what it is (Project_Manag/Docs/Contact/contact_Plan.md, "What a draft holds"). The one thing the app writes in is what a failed check of the text [found]: places in files, never their words.
 */
fun contactDraft(reason: ContactReason, found: String? = null): MailDraft {
    val body = buildString {
        append(SettingsAboutContactText.hello).append("\n\n").append(reason.opening).append("\n\n")
        if (found != null) append(SettingsAboutContactText.foundLead).append("\n").append(found).append("\n\n")
        reason.questions.forEach { append(it).append("\n\n") }
    }.trimEnd()
    return MailDraft(SupportContact.EMAIL, "Tatmain: ${reason.subjectPart}", body)
}
