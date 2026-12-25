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
import com.example.quran.core.model.translation.TranslationChoice

internal fun textCredits(translations: List<TranslationChoice>) = CreditSection("text", "The Quran text", listOfNotNull(
    CreditEntry(
        id = "text:arabic", name = "The Arabic text and the surah details", providerId = DataProvider.Tanzil.creditId,
        facts = listOf("The Uthmani text of the Quran, the names of the surahs and the number of their ayat come from the Tanzil Project. The text is shown exactly as Tanzil publishes it."),
        notice = CreditNotice("License: Creative Commons Attribution 3.0. Copying the text unchanged is allowed, changing it is not."),
        address = DataProvider.Tanzil.address,
    ),
    CreditEntry(
        id = "text:translations", name = "Translations", providerId = DataProvider.Tanzil.creditId,
        facts = listOf("The translations in this app come from the Tanzil Project. They are provided for non-commercial use, and each one belongs to its translator and publisher."),
        notice = CreditNotice("Terms: ${License.TanzilTranslation.short}.", License.TanzilTranslation.long, moreLabel = "Read the terms", lessLabel = "Hide the terms"),
        address = "${DataProvider.Tanzil.address}/trans", translations = translations.filterNot { it.fromQuranEnc },
    ),
    quranEncCredit(translations.filter { it.fromQuranEnc }),
))

/** QuranEnc asks for its name, the translators and the version of each text (Quran_Resources, External/Written_Translations/requirements.md). Null in a build without one of its texts. */
private fun quranEncCredit(translations: List<TranslationChoice>): CreditEntry? {
    if (translations.isEmpty()) return null
    val versions = translations.joinToString(", ") { "${it.language} ${it.version}" }
    return CreditEntry(
        id = "text:quranenc", name = "Translations with explanations", providerId = DataProvider.QuranEnc.creditId,
        facts = listOf("QuranEnc.com shares these translations together with what the translators explain. Both are shown exactly as published.", "Version: $versions."),
        notice = CreditNotice("QuranEnc.com lets everyone use its translations free of charge, as long as nothing is changed."),
        address = DataProvider.QuranEnc.address, translations = translations,
    )
}

internal fun recitationCredits() = CreditSection("recitations", "The recitations", AudioSource.entries.map { source ->
    val reciters = Reciters.all.filter { it.source == source }.map { it.name }
    CreditEntry(
        id = "audio:${source.name}", name = "Recitations from ${source.displayName}", providerId = source.provider.creditId,
        facts = listOf(source.credit, (if (reciters.size == 1) "Reciter: " else "Reciters: ") + reciters.joinedWithAnd() + "."), address = source.address,
    )
} + listOfNotNull(ayahTimesCredit()))

/** The times of QUD, fetched by the phone from QUD's own release. The name is the credit its license asks for, in its words; the license is linked as it asks too (section 1). Null in a build without such a voice. */
internal fun ayahTimesCredit(): CreditEntry? {
    val voices = Reciters.all.count { (it.shape as? AudioShape.PerSurah)?.qud != null }
    if (voices == 0) return null
    return CreditEntry(
        id = AYAH_TIMES_CREDIT, name = QudVoice.CREDIT, providerId = QUD_CREDIT_ID,
        facts = listOf("The times that say where each ayah begins in the recordings of $voices reciters. The app fetches them from QUD's own release."),
        notice = CreditNotice("License: QUA Dataset License 1.0. What the app does with these times stays free for everyone."),
        address = QudVoice.LICENSE_ADDRESS,
    )
}

internal const val AYAH_TIMES_CREDIT = "times:qud"
internal const val QUD_CREDIT_ID = "qud"

