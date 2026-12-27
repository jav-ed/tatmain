package com.example.quran.feature.settings.about.mistakes

import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.mistakes.TranslationMistakes

/** One translation on the page of the known mistakes. */
internal class MistakeRow(val id: String, val name: String, val mistakes: TranslationMistakes, val onThisPhone: Boolean)

/**
 * The translations with a known mistake, by the name of their language. For one [onThisPhone] the text itself says which mistakes it has ([held]), as the notice at the ayah does: it can be an
 * older version than the current one.
 */
internal suspend fun mistakeRows(list: TranslationList, onThisPhone: Set<String>, held: suspend (id: String) -> TranslationMistakes): List<MistakeRow> {
    val packs = list.packs.associateBy { TranslationPacks.translationId(it.id) }
    fun row(id: String, mistakes: TranslationMistakes, here: Boolean) = packs.getValue(id).let { MistakeRow(id, "${it.shownDetail} · ${it.title}", mistakes, here) }
    val here = onThisPhone.filter { it in list.idsWithMistakes }.map { row(it, held(it), here = true) }.filter { it.mistakes.all.isNotEmpty() }
    val elsewhere = list.currentMistakes.filterKeys { it.id !in onThisPhone }.map { (edition, mistakes) -> row(edition.id, mistakes, here = false) }
    return (here + elsewhere).sortedBy { it.name }
}
