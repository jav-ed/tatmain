package com.example.quran.core.translations.list

import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.model.AyahRef
import com.example.quran.core.translations.mistakes.KnownMistake
import com.example.quran.core.translations.mistakes.MistakeKind
import com.example.quran.core.translations.mistakes.TranslationMistakes

/**
 * What we know about the translations: which one can be downloaded in which version, and which mistakes are known in which version. It is written by a script (Quran_Resources,
 * `Code/Translations/app_list.py`, where every line is explained), ships with the app, and a newer one can come from our address ([TranslationListFiles]). [release] says which of two is newer.
 */
class TranslationList(val release: Int, val packs: List<DownloadPack>, private val mistakes: Map<Edition, TranslationMistakes>, private val explanations: Map<String, Int> = emptyMap()) {
    /** One version of one text: Tanzil names it by a date, QuranEnc by a number. */
    data class Edition(val id: String, val version: String)

    /** The mistakes known in [version] of the translation [id]. None is known in most, and none in a version our list does not name: that one is newer, or older than our look at it. */
    fun mistakesIn(id: String, version: String): TranslationMistakes = mistakes[Edition(id, version)] ?: TranslationMistakes.None

    /** How many explanations of its translators the current version of the text [id] has. */
    fun explanationsIn(id: String): Int = explanations[id] ?: 0

    /** Every version with known mistakes that is the current one, in the order of the list. */
    val currentMistakes: Map<Edition, TranslationMistakes> by lazy {
        val current = packs.map { Edition(TranslationPacks.translationId(it.id), checkNotNull(it.version) { "${it.id} has no version" }) }.toSet()
        mistakes.filterKeys { it in current }
    }

    /** The translations with a known mistake in one version or another. */
    val idsWithMistakes: Set<String> get() = mistakes.keys.mapTo(mutableSetOf()) { it.id }

    companion object {
        fun parse(text: String): TranslationList {
            require(text.endsWith('\n')) { "The list of translations is cut off" }
            val lines = text.dropLast(1).lines()
            val release = lines.first().split('|').takeIf { it.size == 2 && it[0] == "release" }?.get(1)?.toIntOrNull()
            require(release != null && release > 0) { "The list of translations begins with its release, not with: ${lines.first()}" }
            val (named, packs) = lines.drop(1).partition { it.startsWith("$MISTAKE|") }
            return TranslationList(release, TranslationPacks.parse(packs.joinToString("\n")), mistakes(named), TranslationPacks.explanations(packs))
        }

        private fun mistakes(lines: List<String>): Map<Edition, TranslationMistakes> =
            lines.map { it.split('|') }.onEach { require(it.size == 6) { "A line of known mistakes has six fields: ${it.joinToString("|")}" } }
                .groupBy({ Edition(it[1], it[2]) }, { places(it) }).mapValues { (_, places) -> TranslationMistakes(places.flatten().sortedBy { it.first }) }

        private fun places(fields: List<String>): List<KnownMistake> {
            val kind = MistakeKind.entries.firstOrNull { it.listed == fields[3] } ?: error("The list of translations names a mistake this app does not know: ${fields.joinToString("|")}")
            val shown = fields[5]
            return fields[4].split(',').map { place ->
                val ends = place.split('-').map(::ayah)
                KnownMistake(kind, ends.first(), ends.last(), shift = shown.takeIf { ':' !in it && it.isNotEmpty() }?.toInt() ?: 0, shows = shown.takeIf { ':' in it }?.let(::ayah))
            }
        }

        private fun ayah(text: String): AyahRef = text.split(':').also { require(it.size == 2) { "Not a surah and an ayah: $text" } }.let { AyahRef(it[0].toInt(), it[1].toInt()) }

        private const val MISTAKE = "mistake"
    }
}
