package com.example.quran.core.contact.report

import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/**
 * What can be wrong with an ayah, in the words of the person who noticed it (owner, 2026-12-23: "they should have a very easy time to reach out to us"; Project_Manag/Docs/Contact/report_A_Mistake.md).
 * [subject] goes into the subject of the letter and into its first sentence.
 */
enum class ReportReason(val label: String, val subject: String) {
    WordsMissing("Words are missing", "words are missing"),
    OtherWords("It says something else than the text", "it says something else than the text"),
    Sound("The sound is not good", "the sound is not good"),
    Written("A mistake in the written text", "a mistake in the written text"),
    Other("Something else", "something else"),
}

/** The place a report is about. [ayah] is null for a recording that does not say which ayah is heard. */
data class ReportPlace(val surah: Int, val surahName: String, val ayah: Int?) {
    val words: String get() = if (ayah == null) "Surah $surah" else "Ayah $surah:$ayah"
}

/** What the app knows and the reader would otherwise have to look up: who is heard, what is read and which version of the app it is. Nothing about the reader or the phone. */
data class ReportFacts(val reciter: String, val readAloud: String?, val written: List<String>, val app: String?) {
    companion object {
        /** [version] is the app's own, null where the platform does not say it. */
        fun of(settings: ReadingSettings, choices: List<TranslationChoice>, version: String?): ReportFacts = ReportFacts(
            reciter = settings.reciter.name,
            readAloud = settings.translationVoice.takeIf { settings.listenTo != ListenTo.Arabic }?.let { voice ->
                "${voice.language}, " + (voice.reader?.let { "$it reads " } ?: "") + "${voice.translation}, from ${voice.provider.displayName}"
            },
            written = (listOfNotNull(settings.translationId) + settings.extraTranslationIds).mapNotNull { id ->
                choices.firstOrNull { it.id == id }?.let { it.label + (it.version?.let { version -> ", version $version" } ?: "") }
            },
            app = version,
        )
    }
}

/** The letter, finished but for what the reader wants to add. No word of the Quran or of a translation is in it, only where it is. */
fun reportDraft(reason: ReportReason, place: ReportPlace, facts: ReportFacts): MailDraft {
    val body = buildString {
        append("Hello,\n\nI found something wrong: ${reason.subject}.\n\n")
        append("${place.words} (${place.surahName})\n")
        append("Reciter: ${facts.reciter}\n")
        facts.readAloud?.let { append("Translation, read aloud: $it\n") }
        facts.written.forEach { append("Translation, written: $it\n") }
        facts.app?.let { append("App: $it\n") }
        append("\nWhat I noticed (you can leave this empty):\n")
    }
    return MailDraft(SupportContact.EMAIL, "Tatmain: ${reason.subject}, ${place.words.lowercase()}", body)
}
