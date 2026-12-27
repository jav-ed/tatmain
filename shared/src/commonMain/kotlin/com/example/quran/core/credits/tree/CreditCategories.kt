package com.example.quran.core.credits.tree

import com.example.quran.core.credits.sections.AYAH_TIMES_CREDIT
import com.example.quran.core.credits.CreditInventory
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.sections.TRANSLATIONS_READ_ALOUD
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.core.language.words.SharedPagesText

/**
 * The eight kinds of the sources page, in the order the reader sees them. Every section of the inventory has to get a place here: a section that is not placed stops the tree, so a new source
 * can never be left off the page by forgetting it. The words of the hub are ours and typed here once; the counts are counted.
 */
internal fun creditCategories(inventory: CreditInventory, reciters: List<ReciterCredit>): List<CreditCategory> {
    val sections = Sections(inventory)
    val withPhotographs = reciters.filter { it.photographs.isNotEmpty() }
    val photographSection = sections.take("reciter-pictures")
    // The faces come from our server after the install (ReciterFaces), so a phone may not hold them yet. Each one is on the page of its reciter like a photograph; the words about all of them stand here.
    val faceSection = sections.takeIfPresent("reciter-faces")
    val adhan = sections.take("adhan")
    // The recitations are credited on the page of each reciter (their voice comes from the same AudioSource facts the inventory reads), so this section is placed without being shown.
    // Only the source of the ayah times has a block of its own under the list, because it gave the times and no recording.
    val times = sections.take("recitations").entries.filter { it.id == AYAH_TIMES_CREDIT }.map { CreditBlock(it, inventory.thanks(it)) }
    // The readings have a kind of their own: a reader who opens the reciters wants to see reciters, not fifteen blocks on translations first (owner, 2026-12-24: not much text).
    val readings = sections.take("translation-readings")
    val categories = listOf(
        CreditCategory("text", SettingsAboutThanksText.arabicKind, SettingsAboutThanksText.arabicKindLine, null, listOf(sections.blocks("text"))),
        CreditCategory(
            "recitations", DownloadsKindsText.recitations, SettingsAboutThanksText.recitersAndSources(SharedCountsText.reciters(reciters.size)),
            SettingsAboutThanksText.thankReciters(reciters.flatMap { it.sources }.distinct().map { it.displayName }.joinedWithAnd()),
            listOf(CreditPart.ReciterList(null, reciters)) + (if (times.isEmpty()) emptyList() else listOf(CreditPart.Blocks(SettingsAboutThanksText.ayahTimes, times))),
        ),
        CreditCategory("readings", TRANSLATIONS_READ_ALOUD, SharedCountsText.languages(readings.entries.size), null, listOf(sections.blocks(readings))),
        CreditCategory(
            "photographs", PlayerRecitersText.photographs, SharedCountsText.reciters(withPhotographs.size), listOfNotNull(photographSection.intro, faceSection?.intro).joinToString("\n\n"),
            listOf(CreditPart.ReciterList(null, withPhotographs, ReciterCaption.Photographs, note = markWords(reciters.size - withPhotographs.size), address = photographSection.address)),
        ),
        CreditCategory("adhan", DownloadsKindsText.adhanVoices, SharedCountsText.voices(adhan.entries.size), null, listOf(sections.blocks(adhan))),
        CreditCategory("fonts", DownloadsKindsText.fonts, SettingsAboutThanksText.fontsLine, null, listOf(sections.blocks("fonts"))),
        CreditCategory("prayer", SharedPagesText.prayerTimes, SettingsAboutThanksText.prayerTimesLine, null, listOf(sections.blocks("prayer"))),
        CreditCategory("software", SettingsAboutThanksText.softwareAndIcons, SettingsAboutThanksText.softwareLine, null, listOf(sections.blocks("software"))),
    )
    sections.requireAllPlaced()
    return categories
}

/** The line under the list of photographs: honest about the reciters that show their mark instead. Nothing to say when every reciter has one. */
private fun markWords(marked: Int): String? = when (marked) {
    0 -> null
    1 -> SettingsAboutThanksText.oneMark
    else -> SettingsAboutThanksText.marks(marked)
}

/** Reads the sections of the inventory by id and remembers which were placed. */
private class Sections(private val inventory: CreditInventory) {
    private val byId = inventory.sections.associateBy { it.id }
    private val placed = mutableSetOf<String>()

    fun take(id: String): CreditSection {
        placed += id
        return checkNotNull(byId[id]) { "The credit inventory has no section '$id'. The photographs and the adhan voices must be loaded before the credits tree is built." }
    }

    /** Only for a section that arrives after the install. Every other missing section is a broken inventory, see [take]. */
    fun takeIfPresent(id: String): CreditSection? = byId[id]?.also { placed += id }

    fun blocks(id: String, label: String? = null) = blocks(take(id), label)

    /** A source that gave several things of one part is thanked with the first of them, so the same sentence never stands over and over down a page. */
    fun blocks(section: CreditSection, label: String? = null): CreditPart.Blocks {
        val thanked = mutableSetOf<String>()
        return CreditPart.Blocks(label, section.entries.map { entry -> CreditBlock(entry, inventory.thanks(entry).takeIf { entry.providerId?.let(thanked::add) == true }) })
    }

    fun requireAllPlaced() = require(placed == byId.keys) { "Credit sections without a place in the credits tree: ${byId.keys - placed}. Give each one a kind in CreditCategories.kt." }
}
