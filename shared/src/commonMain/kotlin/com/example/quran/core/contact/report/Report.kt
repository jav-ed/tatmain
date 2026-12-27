package com.example.quran.core.contact.report

import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.contact.MailDraft
import com.example.quran.core.contact.SupportContact
import com.example.quran.core.language.words.PlayerSpokenText
import com.example.quran.core.language.words.SettingsAboutContactText
import com.example.quran.core.language.words.SettingsAboutReportText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/**
 * What can be wrong with an ayah, in the words of the person who noticed it (owner, 2026-12-23: "they should have a very easy time to reach out to us"; Project_Manag/Docs/Contact/report_A_Mistake.md).
 * [subject] goes into the subject of the letter. It stays English in every language, because we sort the letters by it; the letter itself is in the language of the reader, who must know what they send.
 */
enum class ReportReason(private val labelWords: () -> String, val subject: String) {
    WordsMissing({ SettingsAboutReportText.wordsMissing }, "words are missing"),
    OtherWords({ SettingsAboutReportText.otherWords }, "it says something else than the text"),
    Sound({ SettingsAboutReportText.sound }, "the sound is not good"),
    Written({ SettingsAboutReportText.written }, "a mistake in the written text"),
    Other({ SettingsAboutReportText.other }, "something else");

    val label: String get() = labelWords()
}

/** The place a report is about. [ayah] is null for a recording that does not say which ayah is heard. */
data class ReportPlace(val surah: Int, val surahName: String, val ayah: Int?) {
    val words: String get() = if (ayah == null) SettingsAboutReportText.surah(surah) else SharedPlacesText.ayah("$surah:$ayah")

    /** For the subject of the letter, which is English in every language. */
    val inSubject: String get() = if (ayah == null) "surah $surah" else "ayah $surah:$ayah"
}

/** What the app knows and the reader would otherwise have to look up: who is heard, what is read and which version of the app it is. Nothing about the reader or the phone. */
data class ReportFacts(val reciter: String, val readAloud: String?, val written: List<String>, val app: String?) {
    companion object {
        /** [version] is the app's own, null where the platform does not say it. */
        fun of(settings: ReadingSettings, choices: List<TranslationChoice>, version: String?): ReportFacts = ReportFacts(
            reciter = settings.reciter.name,
            readAloud = settings.translationVoice.takeIf { settings.listenTo != ListenTo.Arabic }?.let { voice ->
                voice.reader?.let { SettingsAboutReportText.readBy(voice.languageName, it, voice.translation, voice.provider.displayName) }
                    ?: SettingsAboutReportText.readUnnamed(voice.languageName, voice.translation, voice.provider.displayName)
            },
            written = (listOfNotNull(settings.translationId) + settings.extraTranslationIds).mapNotNull { id ->
                choices.firstOrNull { it.id == id }?.let { it.label + (it.version?.let { version -> PlayerSpokenText.version(version) } ?: "") }
            },
            app = version,
        )
    }
}

/** The letter, finished but for what the reader wants to add. No word of the Quran or of a translation is in it, only where it is. */
fun reportDraft(reason: ReportReason, place: ReportPlace, facts: ReportFacts): MailDraft {
    val body = buildString {
        append(SettingsAboutContactText.hello).append("\n\n").append(SettingsAboutReportText.foundWrong(reason.label)).append("\n\n")
        append("${place.words} (${place.surahName})\n")
        append(SettingsAboutReportText.reciter(facts.reciter)).append("\n")
        facts.readAloud?.let { append(SettingsAboutReportText.readAloud(it)).append("\n") }
        facts.written.forEach { append(SettingsAboutReportText.translation(it)).append("\n") }
        facts.app?.let { append(SettingsAboutReportText.app(it)).append("\n") }
        append("\n").append(SettingsAboutReportText.noticed).append("\n")
    }
    return MailDraft(SupportContact.EMAIL, "Tatmain: ${reason.subject}, ${place.inSubject}", body)
}
