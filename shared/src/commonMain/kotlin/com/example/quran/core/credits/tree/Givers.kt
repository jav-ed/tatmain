package com.example.quran.core.credits.tree

import com.example.quran.core.audio.Reciter
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.credits.CreditProvider
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.sections.INDO_PAK_CREDIT
import com.example.quran.core.credits.sections.QUD_CREDIT_ID
import com.example.quran.core.credits.creditId
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.PlayerSpokenText
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.language.words.SharedCountsText

/**
 * One of those who made a whole work available (Tanzil, MP3Quran.net ...): the first names of the thanks page, before the reciters (owner, 2026-12-24). [gave] is the short line under the
 * name, [gifts] what the giver's own page shows.
 */
class Giver(val provider: CreditProvider, val gave: String, val gifts: List<Gift>) {
    init { require(gave.isNotBlank() && gifts.isNotEmpty()) { "The giver '${provider.id}' needs a line that says what they gave, and a gift" } }

    val id: String get() = provider.id
    val name: String get() = provider.names.joinedWithAnd()
}

/** What a giver's page shows. Depth follows length: a few things stand on the page itself, a long list is one row that opens the kind it belongs to. */
sealed interface Gift {
    data class Block(val entry: CreditEntry) : Gift
    data class Kind(val title: String, val summary: String, val categoryId: String) : Gift
}

/**
 * The givers in the order of the page. They are the providers with the du'a (Project_Manag/Docs/Brand/thanks_And_Dua.md), because the page says it once for all of them. A provider with the
 * du'a that has no line here stops the tree, so nobody can be left off the page by forgetting them. Everyone else is thanked plainly under the kinds.
 */
internal fun givers(inventory: CreditInventory, reciters: List<Reciter>): List<Giver> {
    val lines = giverLines(reciters)
    val present = inventory.providers.filter { it.islamicInstitution }.associateBy { it.id }
    require(lines.keys.containsAll(present.keys)) { "Givers without a line on the thanks page: ${present.keys - lines.keys}. Say what each one gave in Givers.kt." }
    val absent = lines.keys - present.keys - LATE_GIVERS
    require(absent.isEmpty()) { "The thanks page names givers the credit inventory does not have: $absent" }
    return lines.filterKeys { it in present }.map { (id, gave) -> Giver(present.getValue(id), gave, inventory.sections.flatMap { giftsOf(id, it) }) }
}

// Listed only once a voice or a face of theirs is there (CreditInventory.create); every other giver is always present.
private val LATE_GIVERS = setOf(DataProvider.AlAdhan.creditId, DataProvider.TwoHolyMosques.creditId)

private fun giverLines(reciters: List<Reciter>): Map<String, String> {
    fun voices(provider: DataProvider) = SharedCountsText.voices(reciters.count { it.source.provider == provider })
    return linkedMapOf(
        DataProvider.Tanzil.creditId to SettingsAboutThanksText.gaveArabic,
        "king-fahd" to SettingsAboutThanksText.gaveLetters,
        DataProvider.MP3Quran.creditId to SettingsAboutThanksText.gaveRecitations(voices(DataProvider.MP3Quran)),
        DataProvider.IslamicNetwork.creditId to SettingsAboutThanksText.gaveRecitations(voices(DataProvider.IslamicNetwork)),
        DataProvider.QuranEnc.creditId to SettingsAboutThanksText.withExplanations,
        QUD_CREDIT_ID to SettingsAboutThanksText.gaveTimes,
        "quranwbw" to SettingsAboutThanksText.gaveIndoPak,
        DataProvider.IslamHouse.creditId to SettingsAboutThanksText.gaveSpoken,
        DataProvider.AlAdhan.creditId to SettingsAboutThanksText.gaveAdhan,
        DataProvider.TwoHolyMosques.creditId to SettingsAboutThanksText.gaveImams,
    )
}

private fun giftsOf(providerId: String, section: CreditSection): List<Gift> {
    val entries = section.entries.filter { it.providerId == providerId }
    if (entries.isEmpty()) return emptyList()
    return when (section.id) {
        // Of a source of recitations the page says what they share and where they are found. The reciters it also names are a long list, so they are a row that opens it.
        "recitations" -> entries.flatMap {
            if (it.id.startsWith("audio:")) listOf(inShort(it.copy(name = DownloadsKindsText.recitations)), Gift.Kind(SettingsAboutThanksText.theReciters, SettingsAboutThanksText.everyVoice, "recitations"))
            // QUD's licence asks for its credit in its own words, so this one stands whole.
            else listOf(Gift.Block(it))
        }
        // The permission for the Indo-Pak letters asks for every name of its credit (FontCredits.kt), so it is never shown in part: a row opens the whole of it.
        "fonts" -> entries.map { if (it.id == INDO_PAK_CREDIT) Gift.Kind(SettingsAboutThanksText.gaveIndoPak, SettingsAboutThanksText.indoPakLine, "fonts") else inShort(it) }
        // However few, these are pictures of people: the page of the kind has them with their faces.
        "reciter-faces" -> listOf(Gift.Kind(SettingsAboutThanksText.picturesKind, SettingsAboutThanksText.picturesLine, "photographs"))
        "translation-readings" -> if (entries.size <= SHOWN_WHOLE) entries.map(::inShort) else listOf(Gift.Kind(PlayerSpokenText.title, SharedCountsText.languages(entries.size), "readings"))
        else -> entries.map(::inShort)
    }
}

/** One thing a giver gave, in one sentence, with its translators and its address. The terms, versions and notices stand whole under "Sources and licences" (owner, 2026-12-24: not much text). */
private fun inShort(entry: CreditEntry): Gift = Gift.Block(entry.copy(facts = entry.facts.take(1), notice = null))

/** Up to this many things stand on the giver's page itself. */
private const val SHOWN_WHOLE = 3
