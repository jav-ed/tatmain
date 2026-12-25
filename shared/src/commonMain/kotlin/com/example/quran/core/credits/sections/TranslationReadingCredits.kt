package com.example.quran.core.credits.sections

import com.example.quran.core.audio.spoken.SpokenShape
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.creditId

/** Who reads the translations aloud, what they read and where the recordings come from (feature A14). They are named apart from the reciters, because they read a translation and do not recite. */
internal fun translationReadingCredits() = CreditSection("translation-readings", TRANSLATIONS_READ_ALOUD, TranslationVoices.all.map { voice ->
    CreditEntry(
        id = "reading:${voice.id}", name = voice.title, providerId = voice.provider.creditId,
        facts = listOfNotNull("${voice.language}: reads the translation of ${voice.translation}. ${voice.provider.displayName} shares the recording.", voice.version?.let { "The translation was at version $it when the reading was taken up." }, unnamed(voice), ourTimes(voice)),
        address = voice.provider.address,
    )
})

// A reading of whole surahs comes without the places of its ayat, so those are ours, and a mistake in them is ours too.
private fun ourTimes(voice: TranslationVoice): String? = "We found where each ayah begins in it. The recording itself is unchanged.".takeIf { voice.shape is SpokenShape.PerSurah }

private fun unnamed(voice: TranslationVoice): String? = "${voice.provider.displayName} does not name the reader.".takeIf { voice.reader == null }

internal const val TRANSLATIONS_READ_ALOUD = "Translations read aloud"
