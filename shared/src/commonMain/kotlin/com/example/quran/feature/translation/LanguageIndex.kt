package com.example.quran.feature.translation

import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.language.languageName
import com.example.quran.core.language.words.TranslationsChooseText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.isTransliteration

/** One row even when an edition is both built in and listed by the provider. */
internal class Edition(val choice: TranslationChoice, val installed: Boolean, val pack: DownloadPack?) {
    private val keywords = listOfNotNull(choice.language, choice.languageName, choice.name, pack?.by).joinToString(" ")
    fun matches(words: List<String>) = words.all { keywords.contains(it, ignoreCase = true) }
}

/** [name] is the English one of the sources, by which a language is opened and remembered; [shownName] what the reader sees. */
internal class Language(val name: String, val editions: List<Edition>) {
    val shownName: String get() = languageName(name)
    private val installed = editions.count { it.installed }
    val offline = installed > 0

    fun summary(chosen: Edition?): String = when {
        chosen != null -> chosen.choice.name
        editions.size == 1 -> editions.single().choice.name
        installed in 1 until editions.size -> TranslationsChooseText.someOffline(installed, editions.size - installed)
        else -> TranslationsChooseText.editions(editions.size)
    }

    fun matchesDevice(code: String) = editions.any { it.choice.id.substringBefore('.') == code }
}

internal class LanguageIndex(installed: List<TranslationChoice>, catalogue: List<DownloadPack>) {
    private val packs = catalogue.associateBy { TranslationPacks.translationId(it.id) }
    private val available = installed.associateBy { it.id }
    private val editions = (available.keys + packs.keys).map { id ->
        val pack = packs[id]
        val choice = available[id] ?: checkNotNull(pack).let { TranslationChoice(id, it.detail, it.title) }
        Edition(choice, id in available, pack)
    }
    val aids = editions.filter { it.choice.id.isTransliteration() }
    val languages = editions.filterNot { it.choice.id.isTransliteration() }
        .groupBy { it.choice.language }.map { (name, group) -> Language(name, group) }.sortedBy { it.shownName }

    fun search(query: String): List<Language> {
        val words = query.trim().split(' ').filter(String::isNotEmpty)
        if (words.isEmpty()) return languages
        return languages.mapNotNull { language ->
            val matches = language.editions.filter { it.matches(words) }
            if (matches.isEmpty()) null else Language(language.name, matches)
        }
    }
}
