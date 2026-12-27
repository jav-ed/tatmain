package com.example.quran.core.credits.sections

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.AudioSource
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.timing.qud.QudVoice
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditNotice
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.creditId
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.SettingsThanksText
import com.example.quran.core.model.translation.TranslationChoice

internal fun textCredits(translations: List<TranslationChoice>) = CreditSection("text", SettingsThanksText.arabicText, listOfNotNull(
    CreditEntry(
        id = "text:arabic", name = SettingsThanksText.arabicAndDetails, providerId = DataProvider.Tanzil.creditId,
        facts = listOf(SettingsThanksText.arabicHow),
        notice = CreditNotice(SettingsThanksText.arabicLicence),
        address = DataProvider.Tanzil.address,
    ),
    CreditEntry(
        id = "text:translations", name = DownloadsKindsText.translations, providerId = DataProvider.Tanzil.creditId,
        facts = listOf(SettingsThanksText.translationsHow),
        notice = CreditNotice(SettingsThanksText.terms(License.TanzilTranslation.short), License.TanzilTranslation.long, moreLabel = SettingsThanksText.readTerms, lessLabel = SettingsThanksText.hideTerms),
        address = "${DataProvider.Tanzil.address}/trans", translations = translations.filterNot { it.fromQuranEnc },
    ),
    quranEncCredit(translations.filter { it.fromQuranEnc }),
))

/** QuranEnc asks for its name, the translators and the version of each text (Quran_Resources, External/Written_Translations/requirements.md). Null in a build without one of its texts. */
private fun quranEncCredit(translations: List<TranslationChoice>): CreditEntry? {
    if (translations.isEmpty()) return null
    val versions = translations.joinToString(", ") { "${it.languageName} ${it.version}" }
    return CreditEntry(
        id = "text:quranenc", name = SettingsThanksText.withExplanations, providerId = DataProvider.QuranEnc.creditId,
        facts = listOf(SettingsThanksText.withExplanationsHow, SettingsThanksText.versions(versions)),
        notice = CreditNotice(SettingsThanksText.quranEncFree),
        address = DataProvider.QuranEnc.address, translations = translations,
    )
}

internal fun recitationCredits() = CreditSection("recitations", SettingsThanksText.theRecitations, AudioSource.entries.map { source ->
    val reciters = Reciters.all.filter { it.source == source }.map { it.name }
    CreditEntry(
        id = "audio:${source.name}", name = SettingsThanksText.recitationsFrom(source.displayName), providerId = source.provider.creditId,
        facts = listOf(source.credit, (if (reciters.size == 1) SettingsThanksText.reciterLead + " " else SettingsThanksText.recitersLead + " ") + reciters.joinedWithAnd() + "."), address = source.address,
    )
} + listOfNotNull(ayahTimesCredit()))

/** The times of QUD, fetched by the phone from QUD's own release. The name is the credit its license asks for, in its words; the license is linked as it asks too (section 1). Null in a build without such a voice. */
internal fun ayahTimesCredit(): CreditEntry? {
    val voices = Reciters.all.count { (it.shape as? AudioShape.PerSurah)?.qud != null }
    if (voices == 0) return null
    return CreditEntry(
        id = AYAH_TIMES_CREDIT, name = QudVoice.CREDIT, providerId = QUD_CREDIT_ID,
        facts = listOf(SettingsThanksText.qudTimes(voices)),
        notice = CreditNotice(SettingsThanksText.qudLicence),
        address = QudVoice.LICENSE_ADDRESS,
    )
}

internal const val AYAH_TIMES_CREDIT = "times:qud"
internal const val QUD_CREDIT_ID = "qud"

