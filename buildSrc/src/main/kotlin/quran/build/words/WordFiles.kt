package quran.build.words

import groovy.json.JsonSlurper
import java.io.File

/** One language of the interface, a row of languages.json. English is the source: its files say which sentences exist. */
internal class WordLanguage(val name: String, val tag: String, val ownName: String, val rightToLeft: Boolean, val plural: String, val complete: Boolean)

/** One sentence. [forms] has the one form "" for a plain sentence, and a form per count ("one", "other") for a counted one. */
internal class Sentence(val key: String, val forms: Map<String, String>) {
    val counted get() = "" !in forms

    /** The names in braces, in the order they are met first. Every form of a sentence takes the same names, {count} aside: "One day" needs no number. */
    val names: List<String> = forms.values.flatMap { form -> NAME.findAll(form).map { it.groupValues[1] } }.distinct()
}

/** The sentences of one file. [path] is its place in the folder of the language ("prayer/times"), the same in every language. */
internal class Area(val path: String, val sentences: List<Sentence>)

private val NAME = Regex("""\{([a-z][A-Za-z]*)\}""")
private val KEY = Regex("[a-z][A-Za-z0-9]*")

// The forms a language's rule can ask for (InterfaceLanguage.formOf). "zero" may be added in any language, for a sentence of its own at none ("no slides").
internal val PLURAL_FORMS = mapOf(
    "one-other" to setOf("one", "other"),
)

internal fun readLanguages(folder: File): List<WordLanguage> {
    val file = folder.resolve("languages.json")
    val rows = JsonSlurper().parse(file, "UTF-8") as? List<*> ?: error("$file must be a list of languages")
    val languages = rows.map { raw ->
        val row = raw as Map<*, *>
        fun text(key: String) = row[key] as? String ?: error("A language in $file has no text for \"$key\": $row")
        val direction = text("direction")
        require(direction == "ltr" || direction == "rtl") { "The direction of ${text("name")} in $file is ltr or rtl, not \"$direction\"" }
        val plural = text("plural")
        require(plural in PLURAL_FORMS) { "The plural rule \"$plural\" of ${text("name")} is unknown; add it to PLURAL_FORMS and to InterfaceLanguage.formOf" }
        WordLanguage(text("name"), text("tag"), text("ownName"), direction == "rtl", plural, row["complete"] as? Boolean ?: error("${text("name")} in $file does not say whether it is complete"))
    }
    require(languages.first().tag == "en") { "English is the source of every sentence and stands first in $file" }
    val folders = folder.listFiles { it: File -> it.isDirectory }!!.map { it.name }.toSet()
    require(folders == languages.map { it.tag }.toSet()) { "The folders $folders and the languages of $file differ" }
    return languages
}

/** The areas of one language. A key that starts with // is a note for whoever translates and never reaches the app. */
internal fun readAreas(folder: File, language: WordLanguage): List<Area> =
    folder.resolve(language.tag).let { root -> root.walkTopDown().filter { it.isFile }.map { it to it.relativeTo(root).invariantSeparatorsPath } }.sortedBy { it.second }.toList().map { (file, place) ->
        require(place.endsWith(".json")) { "$file is not a word file; only .json files belong into the folder of a language" }
        val path = place.removeSuffix(".json")
        require(path.split('/').all(KEY::matches)) { "$file: folders and files of words are named in camelCase, they become the name of a Kotlin object" }
        val raw = JsonSlurper().parse(file, "UTF-8") as? Map<*, *> ?: error("$file must be one object of sentences")
        Area(path, raw.filterKeys { !(it as String).startsWith("//") }.map { (key, value) ->
            require(KEY.matches(key as String)) { "$file: the key \"$key\" is not in camelCase" }
            val forms = when (value) {
                is String -> mapOf("" to value)
                is Map<*, *> -> value.map { (form, text) -> form as String to (text as? String ?: error("$file: $key.$form is not a text")) }.toMap()
                else -> error("$file: $key is neither a sentence nor the forms of a counted one")
            }
            require(forms.values.all { it.isNotBlank() }) { "$file: $key is empty; leave a sentence out until it is translated" }
            val sentence = Sentence("${path.replace('/', '.')}.$key", forms)
            forms.forEach { (form, text) -> require(text.count { it == '{' } == NAME.findAll(text).count()) { "$file: a brace in $key $form does not hold a camelCase name: $text" } }
            if (sentence.counted) {
                val needed = PLURAL_FORMS.getValue(language.plural)
                require(forms.keys - "zero" == needed) { "$file: $key needs the forms $needed (and may have zero), it has ${forms.keys}" }
            }
            sentence
        })
    }
