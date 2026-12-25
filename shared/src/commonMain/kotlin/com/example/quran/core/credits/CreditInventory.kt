package com.example.quran.core.credits

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.credits.sections.adhanCredits
import com.example.quran.core.credits.sections.faceCredits
import com.example.quran.core.credits.sections.fontCredits
import com.example.quran.core.credits.sections.pictureCredits
import com.example.quran.core.credits.sections.prayerCredits
import com.example.quran.core.credits.sections.recitationCredits
import com.example.quran.core.credits.sections.softwareCredits
import com.example.quran.core.credits.sections.textCredits
import com.example.quran.core.credits.sections.translationReadingCredits
import com.example.quran.core.model.translation.TranslationChoice
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** One source for attribution in the app and a future thanks page; permissions remain in the maintained asset register. */
class CreditInventory private constructor(val providers: List<CreditProvider>, val sections: List<CreditSection>) {
    private val byProvider = providers.associateBy { it.id }

    init {
        requireUnique("provider", providers.map { it.id })
        requireUnique("section", sections.map { it.id })
        sections.forEach { section ->
            require(section.id.isNotBlank() && section.title.isNotBlank() && section.entries.isNotEmpty()) { "Credit section '${section.id}' needs an ID, title and at least one asset" }
            require(section.entries.none { it.picture != null } || section.entries.all { it.picture != null }) { "Credit section '${section.id}' mixes portraits with ordinary source blocks" }
        }
        val entries = sections.flatMap { it.entries }
        requireUnique("asset", entries.map { it.id })
        providers.forEach { provider ->
            require(provider.id.isNotBlank() && provider.names.isNotEmpty() && provider.names.none { it.isBlank() }) { "Credit provider '${provider.id}' needs an ID and every thanked name" }
        }
        entries.forEach { entry ->
            require(entry.id.isNotBlank() && entry.name.isNotBlank()) { "Credit asset '${entry.id}' needs an ID and a name" }
            require(entry.providerId == null || entry.providerId in byProvider) { "Credit asset '${entry.id}' refers to unknown provider '${entry.providerId}'" }
            require(entry.facts.isNotEmpty() && entry.facts.none { it.isBlank() }) { "Credit asset '${entry.id}' needs its source facts" }
            require(entry.notice == null || entry.notice.short.isNotBlank()) { "Credit asset '${entry.id}' has an empty notice" }
            require(entry.picture == null || entry.translations.isEmpty()) { "Credit asset '${entry.id}' cannot be both a portrait and a translation table" }
        }
        val unused = byProvider.keys - entries.mapNotNull { it.providerId }.toSet()
        require(unused.isEmpty()) { "Credit providers have no asset entry: $unused. Add their attribution or keep internal-only providers out of the reader inventory." }
    }

    fun thanks(entry: CreditEntry): String? = entry.providerId?.let { id ->
        checkNotNull(byProvider[id]) { "Credit asset '${entry.id}' refers to unknown provider '$id'" }.thanks
    }

    /** No device choices or Tanzil translation listing are exported. Names in the app's translator table stay local to that view. */
    fun metadataJson(): String {
        val sourceSections = sections.map { section -> section.copy(entries = section.entries.map { it.copy(translations = emptyList()) }) }
        // Version 2 identifies each original photograph separately and carries optional delivery/change metadata.
        val publication = CreditMetadata(2, providers.map { CreditProviderMetadata(it.id, it.names, it.islamicInstitution, it.thanks) }, sourceSections)
        return Json { prettyPrint = true; encodeDefaults = true }.encodeToString(publication)
    }

    companion object {
        fun create(translations: List<TranslationChoice>, pictures: Collection<PictureCredit>, voices: List<com.example.quran.core.prayer.adhan.AdhanVoice> = emptyList()): CreditInventory {
            val sections = listOfNotNull(
                textCredits(translations), recitationCredits(), translationReadingCredits(), adhanCredits(voices), pictureCredits(pictures), faceCredits(pictures), fontCredits(), prayerCredits(), softwareCredits(),
            )
            // A provider that gives only adhan voices is listed when one of its voices is (the credits refuse a provider with no entry).
            val adhanProviders = voices.map { it.pack.provider.creditId }.toSet()
            // The Presidency of the two Holy Mosques is listed when a face taken from it is (ReciterFaces); the credits refuse a provider with no entry.
            val faceProviders = pictures.filter { it.fromTwoHolyMosques }.map { it.creditProviderId() }.toSet()
            return CreditInventory(creditProviders(pictures).filter { (it.id !in adhanOnlyProviderIds || it.id in adhanProviders) && (it.id != twoHolyMosquesId || it.id in faceProviders) }, sections)
        }
    }
}

private val twoHolyMosquesId = com.example.quran.core.download.model.DataProvider.TwoHolyMosques.creditId

private val adhanOnlyProviderIds = listOf(com.example.quran.core.download.model.DataProvider.Commons, com.example.quran.core.download.model.DataProvider.AlAdhan).map { it.creditId }.toSet()

internal fun requireUnique(kind: String, ids: List<String>) {
    val duplicates = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    require(duplicates.isEmpty()) { "Credits have duplicate $kind IDs: $duplicates" }
}

@Serializable
private data class CreditMetadata(val schemaVersion: Int, val providers: List<CreditProviderMetadata>, val sections: List<CreditSection>)

@Serializable
private data class CreditProviderMetadata(val id: String, val names: List<String>, val islamicInstitution: Boolean, val thanks: String)
