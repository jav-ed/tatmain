package com.example.quran.core.credits

import com.example.quran.core.download.model.thanksWords
import com.example.quran.core.download.model.thanks
import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.credits.sections.QUD_CREDIT_ID
import com.example.quran.core.credits.sections.isFace
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.language.words.SettingsAboutThanksText

internal val DataProvider.creditId: String get() = "download:$name"
internal fun PictureCredit.photographerId(): String = "photographer:$author"

/** A face taken from the Presidency of the two Holy Mosques is thanked as that institution, with the du'a (Brand/thanks_And_Dua.md), never as a plain photographer. */
internal val PictureCredit.fromTwoHolyMosques: Boolean get() = isFace && author.substringBefore(',') == DataProvider.TwoHolyMosques.displayName

/** The thanks for one picture, on the page of that picture. */
val PictureCredit.thanks: String get() = if (fromTwoHolyMosques) DataProvider.TwoHolyMosques.thanks() else thanksWords(listOf(author), islamicInstitution = false)

internal fun PictureCredit.creditProviderId(): String = if (fromTwoHolyMosques) DataProvider.TwoHolyMosques.creditId else photographerId()

/** Download identities/flags come from their existing owner. Other parties answer the same explicit du'a rule here. */
internal fun creditProviders(pictures: Collection<PictureCredit>): List<CreditProvider> =
    DataProvider.entries.filter { it.creditInApp }.map { CreditProvider(it.creditId, listOf(it.displayName), it.islamicInstitution) } + listOf(
        plain("amiri", "Khaled Hosny", SettingsAboutThanksText.amiri),
        plain("noto-nastaliq", SettingsAboutThanksText.noto),
        // An Islamic institution by the owner's table, shared by the Uthmanic and Indo-Pak assets, not a download provider yet.
        // Project_Manag/Docs/Brand/thanks_And_Dua.md owns this classification.
        CreditProvider("king-fahd", listOf("King Fahd Glorious Quran Printing Complex"), islamicInstitution = true),
        // A Quran project, with the du'a by the owner's word (2026-11-30).
        CreditProvider("quranwbw", listOf("QuranWBW.com"), islamicInstitution = true),
        // Islamic work by Muslims, so the du'a (owner, 2026-12-03: "QUD is Islamic for us").
        CreditProvider(QUD_CREDIT_ID, listOf("QUD Technologies"), islamicInstitution = true),
        plain("batoul-apps", "Batoul Apps"),
        plain("geonames", "GeoNames"),
        plain("software", "JetBrains", "Google", "Paul de Vrieze", SettingsAboutThanksText.sqldelight),
        plain("compose-unstyled", "Composable Horizons"),
        plain("lucide", SettingsAboutThanksText.lucide, SettingsAboutThanksText.feather),
    ) + pictures.filterNot { it.fromTwoHolyMosques }.distinctBy { it.author }.map { plain(it.photographerId(), it.author) }

// A person or company gets plain thanks. The helper's name makes that choice explicit instead of giving the flag a default.
private fun plain(id: String, vararg names: String) = CreditProvider(id, names.toList(), islamicInstitution = false)
