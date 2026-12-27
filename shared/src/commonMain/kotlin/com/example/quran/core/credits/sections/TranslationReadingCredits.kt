package com.example.quran.core.credits.sections

import com.example.quran.core.audio.spoken.SpokenShape
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.creditId
import com.example.quran.core.language.words.PlayerSpokenText
import com.example.quran.core.language.words.SettingsAboutThanksText

/** Who reads the translations aloud, what they read and where the recordings come from (feature A14). They are named apart from the reciters, because they read a translation and do not recite. */
internal fun translationReadingCredits() = CreditSection("translation-readings", TRANSLATIONS_READ_ALOUD, TranslationVoices.all.map { voice ->
    CreditEntry(
        id = "reading:${voice.id}", name = voice.title, providerId = voice.provider.creditId,
        facts = listOfNotNull(SettingsAboutThanksText.reads(voice.languageName, voice.translation, voice.provider.displayName), voice.version?.let { SettingsAboutThanksText.readVersion(it) }, unnamed(voice), ourTimes(voice)),
        address = voice.provider.address,
    )
})

// A reading of whole surahs comes without the places of its ayat, so those are ours, and a mistake in them is ours too.
private fun ourTimes(voice: TranslationVoice): String? = SettingsAboutThanksText.foundTimes.takeIf { voice.shape is SpokenShape.PerSurah }

private fun unnamed(voice: TranslationVoice): String? = SettingsAboutThanksText.readerUnnamed(voice.provider.displayName).takeIf { voice.reader == null }

internal val TRANSLATIONS_READ_ALOUD: String get() = PlayerSpokenText.title
