package com.example.quran.core.credits.sections

import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.creditId
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.prayer.adhan.AdhanVoice

/** Each voice is credited where it comes from: a recording on Wikimedia Commons with its author and licence, a voice from AlAdhan with its muezzin and AlAdhan's title. */
internal fun adhanCredits(voices: List<AdhanVoice>): CreditSection? = if (voices.isEmpty()) null else CreditSection(
    "adhan", SettingsAboutThanksText.adhanRecordings, voices.map { voice ->
        val license = voice.pack.license
        when (val provider = voice.pack.provider) {
            DataProvider.Commons -> CreditEntry("adhan:${voice.id}", voice.name, provider.creditId,
                facts = listOf(SettingsAboutThanksText.adhanSource(voice.sourceTitle, voice.author),
                    voice.processingNotice, SettingsAboutThanksText.noEndorsement),
                notice = CreditNotice(license.short, SettingsAboutThanksText.licenceAt(license.long, license.address)),
                address = voice.sourcePage.removePrefix("https://"))
            DataProvider.AlAdhan -> CreditEntry("adhan:${voice.id}", voice.name, provider.creditId,
                facts = listOf(SettingsAboutThanksText.adhanOf(voice.author, voice.sourceTitle), voice.processingNotice),
                notice = CreditNotice(license.short, license.long),
                address = voice.sourcePage.removePrefix("https://"))
            else -> error("Adhan voice ${voice.id} comes from ${provider.displayName}, which has no adhan credit; add one here")
        }
    },
)
