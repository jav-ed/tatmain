package com.example.quran.core.language

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.resources.Res
import kotlinx.serialization.json.Json

/**
 * The app's own words in the language of the interface. The sentences are in shared/src/commonMain/words, one folder per language, and are reached through the objects written from them
 * (HomeText, SettingsText). The Quran, its translations and the wording of the duas are never here (Project_Manag/Docs/Decisions/quran_Text_Boundary.md).
 *
 * One value for the whole process, because sentences are also made where no screen is (a notice, a widget). It is snapshot state, so every screen that shows a sentence is drawn again
 * when the reader chooses another language.
 */
object Words {
    private class Table(val language: InterfaceLanguage, val sentences: Map<String, String>)

    // English is in the code and needs no table.
    private var table by mutableStateOf(Table(InterfaceLanguage.English, emptyMap()))

    val language: InterfaceLanguage get() = table.language

    /** Reads the sentences of [language] and speaks it from then on. */
    suspend fun speak(language: InterfaceLanguage) {
        if (language == table.language) return
        table = Table(language, if (language == InterfaceLanguage.English) emptyMap() else read(language))
    }

    private suspend fun read(language: InterfaceLanguage): Map<String, String> =
        Json.decodeFromString(Res.readBytes("files/words/${language.tag}.json").decodeToString(throwOnInvalidSequence = true))

    /** The sentence [key], or [english] while the language does not have it yet (owner, 2026-12-25: what is not translated is said in English). */
    internal fun say(key: String, english: String, vararg given: Pair<String, Any>): String {
        val now = table
        val translated = now.sentences[key]
        val sentence = fill(translated ?: english, now.language, given)
        return if (translated != null && now.language.rightToLeft) facingRight(sentence) else sentence
    }

    /** The form of the sentence [key] for [count]. A language that does not have it takes the English forms by the English rule. */
    internal fun counted(key: String, count: Int, english: Map<String, String>, vararg given: Pair<String, Any>): String {
        val now = table
        val translated = "$key#other" in now.sentences
        fun form(name: String) = if (translated) now.sentences["$key#$name"] else english[name]
        val rule = if (translated) now.language else InterfaceLanguage.English
        val sentence = (if (count == 0) form("zero") else null) ?: checkNotNull(form(rule.formOf(count))) { "$key has no form for $count in $rule" }
        val filled = fill(sentence, now.language, arrayOf("count" to count, *given))
        return if (translated && now.language.rightToLeft) facingRight(filled) else filled
    }

    private fun fill(sentence: String, language: InterfaceLanguage, given: Array<out Pair<String, Any>>): String =
        given.fold(sentence) { text, (name, value) -> text.replace("{$name}", if (language.rightToLeft && value is String) isolated(value) else value.toString()) }

    // A name in Latin letters inside an Urdu sentence would pull the punctuation beside it to the wrong side. The two marks keep it apart and are not seen.
    private fun isolated(value: String) = "\u2068$value\u2069"

    // A line takes its direction from its first letter and does not look into what is kept apart. An Urdu sentence that begins with "Tatmain", or is made of given names only, would run
    // from the left, so an unseen mark says its direction first. A line without any letter (a time, a number) is left alone.
    private fun facingRight(sentence: String): String {
        var apart = 0
        val first = sentence.firstOrNull { letter ->
            when (letter) {
                '\u2068' -> apart++
                '\u2069' -> apart--
            }
            apart == 0 && letter.isLetter()
        }
        return if (first?.isRightToLeft() ?: sentence.none { it.isLetter() }) sentence else "\u200F$sentence"
    }

    // Hebrew, Arabic and their neighbours, and the joined Arabic forms.
    private fun Char.isRightToLeft() = this in '\u0590'..'\u08FF' || this in '\uFB1D'..'\uFDFF' || this in '\uFE70'..'\uFEFC'

    /**
     * A line of parts joined by " · " ("The Opening · 7 ayat · Makkah"), or null where it needs nothing. In a language that runs from the right a name in Latin letters pulls the number of the
     * next part to itself, so every part is kept apart and the parts follow each other from the right.
     */
    fun partsFromTheRight(line: String): String? {
        if (!language.rightToLeft || !DOT.containsMatchIn(line)) return null
        val dots = DOT.findAll(line).map { it.value }.toList()
        return "\u200F" + line.split(DOT).mapIndexed { index, part -> isolated(part) + dots.getOrElse(index) { "" } }.joinToString("")
    }

    // The space after the dot is a no-break one where the last two words are held together (noWidow).
    private val DOT = Regex(" ·[ \u00A0]")
}
